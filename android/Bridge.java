package oni.android.gamepad;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.Application;
import android.content.Context;
import android.content.SharedPreferences;
import android.hardware.input.InputManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.util.Log;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.view.ViewTreeObserver;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.Arrays;

public final class Bridge implements InvocationHandler, Runnable, InputManager.InputDeviceListener, ViewTreeObserver.OnWindowFocusChangeListener, Application.ActivityLifecycleCallbacks {
    private static final String TAG="ONI-GAMEPAD";
    private static final int ACTION_COUNT=Radial.COUNT;
    private static final long RADIAL_TAP_MS=120;
    private static final long VIEW_HOLD_MS=900, VIEW_TAP_MS=80;
    private final Handler ui=new Handler(Looper.getMainLooper());
    private final float[] axis=new float[6];
    private final boolean[] buttons=new boolean[11], active=new boolean[Config.SOURCES.length];
    private final boolean[] wanted=new boolean[ACTION_COUNT], held=new boolean[ACTION_COUNT], external=new boolean[ACTION_COUNT];
    private Activity activity;
    private InputManager manager;
    private SharedPreferences prefs;
    private View decor;
    private Field backendField;
    private Object original, proxy, controls;
    private Method key, mouse, scroll, move;
    private Config config;
    private AlertDialog editor;
    private RadialView wheel;
    private int wheelOwner=-1,wheelGroup,radialPulse;
    private boolean wheelReady, cursorNeutralGate, wheelChord;
    private final boolean[] triggerGate=new boolean[2];
    private int hat, zoomDirection, retries;
    private boolean running, queued, firstEvent, viewPulse, precision, registered;
    private long viewStart, lastFrame, lastZoom;
    private final Runnable endRadialTap=()->{radialPulse=0;if(running)try{digital();}catch(Throwable ex){fail(ex);}};
    private final Runnable longView=()->{
        if(running && viewStart!=0 && buttons[6] && activity.hasWindowFocus()) openSettings();
    };
    private final Runnable endViewTap=()->{
        viewPulse=false;
        if(running) try{digital();}catch(Throwable ex){fail(ex);}
    };

    public Bridge(){}
    public String install() throws Exception {
        Class<?> player=Class.forName("com.unity3d.player.UnityPlayer",true,getClass().getClassLoader());
        activity=(Activity)player.getField("currentActivity").get(null);
        if(activity==null) throw new IllegalStateException("Unity currentActivity unavailable");
        ui.post(this::attach);
        return "Bridge 1.0.0 scheduled on Android UI thread";
    }
    private static Field field(Class<?> c,String name)throws Exception{
        for(Class<?> t=c;t!=null;t=t.getSuperclass()){
            try{Field f=t.getDeclaredField(name);f.setAccessible(true);return f;}catch(NoSuchFieldException ignored){}
        }
        throw new NoSuchFieldException(name);
    }
    private void attach(){
        try{
            if(activity.isDestroyed()||activity.isFinishing())return;
            ClassLoader cl=activity.getClassLoader();
            Class<?> sink=Class.forName("com.oxydroid.controls.InputSink",true,cl);
            Class<?> api=Class.forName("com.oxydroid.controls.InputSink$Backend",true,cl);
            backendField=field(sink,"backend");
            original=backendField.get(null);
            Object overlay=field(activity.getClass(),"overlay").get(activity);
            if(original==null||overlay==null){
                if(++retries<20){ui.postDelayed(this::attach,500);return;}
                throw new IllegalStateException("Launcher backend or overlay not ready");
            }
            if(!original.getClass().getName().equals("com.oxydroid.game.PlayerInput"))
                throw new IllegalStateException("Unexpected backend: "+original.getClass().getName());
            controls=field(overlay.getClass(),"controls").get(overlay);
            if(controls==null)throw new IllegalStateException("No controls");
            key=api.getMethod("key",int.class,boolean.class);
            mouse=api.getMethod("mouseButton",int.class,boolean.class);
            scroll=api.getMethod("mouseScroll",float.class);
            move=controls.getClass().getMethod("moveCursorBy",float.class,float.class);
            prefs=activity.getSharedPreferences("oni_android_gamepad",Context.MODE_PRIVATE);
            String saved=prefs.getString("profile",null);
            try{config=Config.parse(saved);}
            catch(Exception ex){
                Log.w(TAG,"Invalid saved profile; using defaults without overwriting original",ex);
                if(saved!=null)prefs.edit().putString("profile_rejected",saved).apply();
                config=Config.parse(null);
                android.widget.Toast.makeText(activity,config.isRussian()?"ONI Gamepad: профиль повреждён; используются стандартные настройки":"ONI Gamepad: invalid profile; using defaults",android.widget.Toast.LENGTH_LONG).show();
            }
            proxy=Proxy.newProxyInstance(api.getClassLoader(),new Class<?>[]{api},this);
            sink.getMethod("setBackend",api).invoke(null,proxy);
            running=true;
            manager=(InputManager)activity.getSystemService(Context.INPUT_SERVICE);
            if(manager!=null)manager.registerInputDeviceListener(this,ui);
            decor=activity.getWindow().getDecorView();
            decor.getViewTreeObserver().addOnWindowFocusChangeListener(this);
            activity.getApplication().registerActivityLifecycleCallbacks(this);registered=true;
            Log.i(TAG,"Bridge 1.0.0 installed; profile loaded; hold View to configure.");
        }catch(Throwable ex){fail(ex);}
    }
    @Override public Object invoke(Object p,Method m,Object[] args)throws Throwable{
        if(m.getDeclaringClass()==Object.class){
            switch(m.getName()){
                case "toString":return "ONI Android Gamepad bridge";
                case "hashCode":return System.identityHashCode(p);
                case "equals":return p==args[0];
            }
        }
        String n=m.getName();
        if(n.equals("gamepadAxis")||n.equals("gamepadButton")||n.equals("gamepadDpad")){
            if(Looper.myLooper()==Looper.getMainLooper())accept(n,args);
            else ui.post(()->accept(n,args));
            return null;
        }
        // Keep original events and merge overlapping controller-held mouse/key states on the UI thread.
        if(running && Looper.myLooper()==Looper.getMainLooper() && (n.equals("key")||n.equals("mouseButton"))){
            int id=(Integer)args[0];boolean down=(Boolean)args[1];
            int a=n.equals("key")?id:id==0?Config.LEFT:id==1?Config.RIGHT:id==2?Config.MIDDLE:-1;
            if(a>0 && a<ACTION_COUNT && (n.equals("mouseButton")||a<1000)){
                boolean was=external[a]||held[a];
                external[a]=down;
                boolean now=external[a]||held[a];
                if(was==now && held[a])return null;
            }
        }
        try{return m.invoke(original,args);}catch(InvocationTargetException e){throw e.getCause();}
    }
    private void accept(String n,Object[] a){
        if(!running||editor!=null||!activity.hasWindowFocus())return;
        try{
            if(backendField.get(null)!=proxy){stop();return;}
            if(!firstEvent){firstEvent=true;Log.i(TAG,"First controller event: "+n);}
            if(wheel!=null){acceptWheel(n,a);return;}
            if(n.equals("gamepadAxis")){
                int i=(Integer)a[0];float v=(Float)a[1];
                if(i<0||i>=axis.length||Float.isNaN(v)||Float.isInfinite(v))return;
                v=Math.max(i>=4?0f:-1f,Math.min(1f,v));
                if(i>=4){
                    int t=i-4;
                    if(triggerGate[t]){if(v<=config.triggerThreshold)triggerGate[t]=false;else return;}
                    if(axis[i]<=config.triggerThreshold&&v>config.triggerThreshold){
                        int chord=config.chordAction(i+7,buttons[6]&&viewStart!=0);
                        if(chord!=Config.NONE){
                            ui.removeCallbacks(longView);ui.removeCallbacks(endViewTap);viewStart=0;viewPulse=false;
                            triggerGate[t]=true;
                            if(!openWheel(i+7,chord,true)){digital();wake();}
                            return;
                        }
                    }
                }
                if(axis[i]==v)return;
                boolean changed=config.digitalRegion(i,axis[i])!=config.digitalRegion(i,v);
                axis[i]=v;
                if(cursorNeutralGate && (i==2||i==3) && Radial.sector(axis[2],axis[3])<0 && Math.abs(axis[2])<=config.deadzone && Math.abs(axis[3])<=config.deadzone)cursorNeutralGate=false;
                if(changed)digital();
                wake();return;
            }else if(n.equals("gamepadButton")){
                int i=config.physicalIndex((Integer)a[0]);boolean down=(Boolean)a[1];
                if(i<0||i>=buttons.length||buttons[i]==down)return;
                buttons[i]=down;
                int chord=down?config.chordAction(i,buttons[6]&&viewStart!=0):Config.NONE;
                if(chord!=Config.NONE){
                    // View must be pressed first. Consume the chord even when a drag prevents opening.
                    ui.removeCallbacks(longView);ui.removeCallbacks(endViewTap);viewStart=0;viewPulse=false;
                    if(!openWheel(i,chord,true)){buttons[i]=false;digital();wake();}
                    return;
                }
                if(down&&i!=6&&tryOpenWheel(i))return;
                if(i==6){
                    if(down){viewStart=SystemClock.uptimeMillis();ui.postDelayed(longView,VIEW_HOLD_MS);}
                    else{
                        ui.removeCallbacks(longView);
                        if(viewStart!=0){
                            viewPulse=true;
                            ui.removeCallbacks(endViewTap);ui.postDelayed(endViewTap,VIEW_TAP_MS);
                        }
                        viewStart=0;
                    }
                }
            }else{
                int h=((Integer)a[0])&15;if(hat==h)return;hat=h;
            }
            digital();wake();
        }catch(Throwable ex){fail(ex);}
    }
    private void send(int a,boolean down)throws Exception{
        if(a==Config.LEFT||a==Config.RIGHT||a==Config.MIDDLE)mouse.invoke(original,a==Config.LEFT?0:a==Config.RIGHT?1:2,down);
        else key.invoke(original,a,down);
    }
    private void setHeld(int a,boolean down)throws Exception{
        if(held[a]==down)return;
        if(!external[a])send(a,down);
        held[a]=down;
    }
    private void digital()throws Exception{
        System.arraycopy(buttons,0,active,0,buttons.length);
        active[6]=viewPulse;
        active[11]=axis[4]>config.triggerThreshold;active[12]=axis[5]>config.triggerThreshold;
        active[13]=(hat&1)!=0;active[14]=(hat&2)!=0;active[15]=(hat&4)!=0;active[16]=(hat&8)!=0;
        active[17]=axis[0]<-config.cameraThreshold;active[18]=axis[0]>config.cameraThreshold;
        active[19]=axis[1]<-config.cameraThreshold;active[20]=axis[1]>config.cameraThreshold;
        config.resolve(active,wanted);
        if(radialPulse>0)wanted[radialPulse]=true;
        for(int a:config.outputActions)if(held[a]&&!wanted[a])setHeld(a,false);
        for(int a:config.outputActions)if(wanted[a]&&!held[a])setHeld(a,true);
        precision=wanted[Config.PRECISION];
        int z=(wanted[Config.ZOOM_IN]?1:0)-(wanted[Config.ZOOM_OUT]?1:0);
        if(z!=zoomDirection){
            zoomDirection=z;
            if(z!=0){scroll.invoke(original,(float)z);lastZoom=SystemClock.uptimeMillis();}
        }
    }
    private boolean moving(){return wheel==null&&((!cursorNeutralGate&&(Math.abs(axis[2])>config.deadzone||Math.abs(axis[3])>config.deadzone))||zoomDirection!=0);}
    private void wake(){
        if(running&&!queued&&moving()){
            queued=true;lastFrame=SystemClock.uptimeMillis();ui.postDelayed(this,config.tickMs);
        }
    }
    @Override public void run(){
        queued=false;
        if(!running)return;
        try{
            if(activity.isDestroyed()||activity.isFinishing()||backendField.get(null)!=proxy){stop();return;}
            if(editor!=null||!activity.hasWindowFocus()){resetBoundary();return;}
            long now=SystemClock.uptimeMillis();
            float dt=Math.min(.10f,Math.max(0f,(now-lastFrame)/1000f));lastFrame=now;
            float dx=config.curve(axis[2]),dy=config.curve(axis[3]);
            float speed=config.cursorSpeed*(precision?config.precision:1);
            if(!cursorNeutralGate&&(dx!=0||dy!=0))move.invoke(controls,dx*speed*dt*(config.invertX?-1:1),dy*speed*dt*(config.invertY?-1:1));
            if(zoomDirection!=0&&now-lastZoom>=config.zoomMs){scroll.invoke(original,(float)zoomDirection);lastZoom=now;}
            if(moving()){queued=true;ui.postDelayed(this,config.tickMs);}
        }catch(Throwable ex){fail(ex);}
    }
    private boolean tryOpenWheel(int i)throws Exception{
        boolean layer=false;
        for(int k=0;k<active.length;k++)if(active[k]&&config.base[k]==Config.LAYER){layer=true;break;}
        int action=(layer?config.shifted:config.base)[i];
        if(action<Radial.TOOLS||action>=Radial.COUNT)return false;
        return openWheel(i,action,false);
    }
    private boolean openWheel(int i,int action,boolean chord)throws Exception{
        // Never interrupt a click or an area selection in progress.
        if(held[Config.LEFT]||held[Config.RIGHT]||held[Config.MIDDLE]||external[Config.LEFT]||external[Config.RIGHT]||external[Config.MIDDLE])return false;
        float x=axis[2],y=axis[3];
        reset();
        if(i==11||i==12)triggerGate[i-11]=true;
        axis[2]=x;axis[3]=y;wheelReady=Radial.sector(x,y)<0;
        wheelOwner=i;wheelGroup=action-Radial.TOOLS;wheelChord=chord;
        try{
            ViewGroup root=activity.findViewById(android.R.id.content);
            if(root==null)throw new IllegalStateException("Activity content view unavailable");
            wheel=new RadialView(activity,config.radial,wheelGroup,config.isRussian(),config.wheelScale,config.wheelOpacity);
            root.addView(wheel,new FrameLayout.LayoutParams(-1,-1));
            wheel.bringToFront();
        }catch(Exception ex){
            Log.w(TAG,"Radial menu unavailable",ex);closeWheel();reset();return true;
        }
        return true;
    }
    private void acceptWheel(String n,Object[] a)throws Exception{
        if(n.equals("gamepadAxis")){
            int i=(Integer)a[0];float v=(Float)a[1];
            if(i>=4&&i<=5&&!Float.isNaN(v)&&!Float.isInfinite(v)){
                triggerGate[i-4]=v>config.triggerThreshold;
                if(!triggerGate[i-4]&&wheelOwner==i+7){finishWheel(true);return;}
            }
            if((i==2||i==3)&&!Float.isNaN(v)&&!Float.isInfinite(v)){
                axis[i]=Math.max(-1f,Math.min(1f,v));
                int choice=Radial.sector(axis[2],axis[3]);
                if(choice<0)wheelReady=true;
                wheel.select(wheelReady?choice:-1);
            }
        }else if(n.equals("gamepadButton")){
            int i=config.physicalIndex((Integer)a[0]);boolean down=(Boolean)a[1];
            if(!down&&(i==wheelOwner||(wheelChord&&i==6))){
                finishWheel(true);
            }else if(i==7&&i!=wheelOwner&&down){
                finishWheel(false);
            }
        }
    }
    private void finishWheel(boolean confirm)throws Exception{
        int sector=confirm&&wheelReady?Radial.sector(axis[2],axis[3]):-1;
        int action=sector<0?0:config.radial.codes[wheelGroup][sector];
        float x=axis[2],y=axis[3];
        boolean lt=triggerGate[0],rt=triggerGate[1];
        reset();triggerGate[0]=lt;triggerGate[1]=rt;axis[2]=x;axis[3]=y;
        cursorNeutralGate=Math.abs(x)>config.deadzone||Math.abs(y)>config.deadzone;
        if(action>0&&!external[action]){
            radialPulse=action;digital();ui.postDelayed(endRadialTap,RADIAL_TAP_MS);
        }
    }
    private void closeWheel(){
        if(wheel!=null){
            try{if(wheel.getParent() instanceof ViewGroup)((ViewGroup)wheel.getParent()).removeView(wheel);}
            catch(Exception ex){Log.w(TAG,"Radial overlay cleanup",ex);}
            wheel=null;
        }
        wheelOwner=-1;wheelReady=false;wheelChord=false;
    }
    private void reset(){
        closeWheel();ui.removeCallbacks(endRadialTap);radialPulse=0;cursorNeutralGate=false;
        ui.removeCallbacks(this);ui.removeCallbacks(longView);ui.removeCallbacks(endViewTap);
        queued=false;viewStart=0;viewPulse=false;zoomDirection=0;precision=false;
        Arrays.fill(triggerGate,false);Arrays.fill(axis,0f);Arrays.fill(buttons,false);Arrays.fill(active,false);Arrays.fill(wanted,false);hat=0;
        for(int i=1;i<held.length;i++)if(held[i])try{setHeld(i,false);}catch(Exception ex){Log.w(TAG,"Release failed for action "+i,ex);held[i]=false;}
    }
    // At a lifecycle/input-device boundary, a release event may never arrive.
    // Clear the merged external state as well as controller-held outputs.
    private void resetBoundary(){
        for(int a=1;a<external.length;a++)if(external[a]){
            external[a]=false;
            if(!held[a])try{send(a,false);}catch(Exception ex){Log.w(TAG,"External release failed for "+a,ex);}
        }
        reset();
    }
    private void openSettings(){
        if(editor!=null||!running)return;
        try{
            reset();
            editor=new ProfileEditor(activity,config,updated->{
                try{
                    prefs.edit().putString("profile",updated.pretty()).apply();
                    config=updated;
                    Log.i(TAG,"Controller profile saved");
                }catch(Exception ex){throw new IllegalStateException("Profile save failed",ex);}
            },()->{editor=null;reset();}).show();
        }catch(Throwable ex){Log.e(TAG,"Settings dialog failed",ex);if(editor!=null){try{editor.dismiss();}catch(Exception ignored){}editor=null;}}
    }
    private void fail(Throwable ex){Log.e(TAG,"Bridge failed; restoring original input",ex);stop();}
    private void stop(){
        running=false;
        ui.removeCallbacksAndMessages(null);resetBoundary();
        if(editor!=null){try{editor.dismiss();}catch(Exception ignored){}editor=null;}
        if(manager!=null){try{manager.unregisterInputDeviceListener(this);}catch(Exception ignored){}manager=null;}
        if(decor!=null){try{if(decor.getViewTreeObserver().isAlive())decor.getViewTreeObserver().removeOnWindowFocusChangeListener(this);}catch(Exception ignored){}decor=null;}
        if(registered){try{activity.getApplication().unregisterActivityLifecycleCallbacks(this);}catch(Exception ignored){}registered=false;}
        try{if(backendField!=null&&proxy!=null&&backendField.get(null)==proxy)backendField.set(null,original);}
        catch(Exception ex){Log.e(TAG,"Could not restore backend",ex);}
    }
    @Override public void onWindowFocusChanged(boolean focus){if(!focus)resetBoundary();}
    @Override public void onInputDeviceAdded(int id){}
    @Override public void onInputDeviceChanged(int id){resetBoundary();}
    @Override public void onInputDeviceRemoved(int id){resetBoundary();}
    @Override public void onActivityCreated(Activity a,Bundle b){}
    @Override public void onActivityStarted(Activity a){}
    @Override public void onActivityResumed(Activity a){}
    @Override public void onActivityPaused(Activity a){if(a==activity)resetBoundary();}
    @Override public void onActivityStopped(Activity a){if(a==activity)resetBoundary();}
    @Override public void onActivitySaveInstanceState(Activity a,Bundle b){}
    @Override public void onActivityDestroyed(Activity a){if(a==activity)stop();}
}
