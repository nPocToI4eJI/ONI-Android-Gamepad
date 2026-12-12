package oni.android.gamepad;

import android.app.Activity;
import android.app.Dialog;
import android.view.InputDevice;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.Window;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Button;
import android.graphics.Typeface;
import java.util.Locale;
import java.util.TreeSet;

final class ControllerTest extends Dialog {
    private final Activity a;
    private final boolean ru;
    private TextView status;
    private final TreeSet<Integer> held=new TreeSet<>();
    private int deviceId=-1;
    private String lastKey="", axes="";
    private long lastRender;
    private final android.os.Handler ui=new android.os.Handler(android.os.Looper.getMainLooper());
    private MotionEvent pendingMotion;
    private boolean motionQueued;
    private final Runnable renderMotion=()->{
        motionQueued=false;MotionEvent e=pendingMotion;pendingMotion=null;
        if(e!=null)try{updateAxes(e);}finally{e.recycle();}
    };
    ControllerTest(Activity a,boolean ru){super(a);this.a=a;this.ru=ru;}
    static boolean isPad(int source){
        return (source&InputDevice.SOURCE_GAMEPAD)==InputDevice.SOURCE_GAMEPAD
            ||(source&InputDevice.SOURCE_JOYSTICK)==InputDevice.SOURCE_JOYSTICK
            ||(source&InputDevice.SOURCE_DPAD)==InputDevice.SOURCE_DPAD;
    }
    private String tr(String en,String russian){return ru?russian:en;}
    private int dp(int v){return Math.round(v*a.getResources().getDisplayMetrics().density);}
    @Override protected void onCreate(android.os.Bundle state){
        super.onCreate(state);setTitle(tr("Controller test","Тест геймпада"));
        LinearLayout root=new LinearLayout(a);root.setOrientation(LinearLayout.VERTICAL);root.setPadding(dp(16),dp(8),dp(16),dp(8));
        TextView help=new TextView(a);help.setText(tr("Raw Android input. Press buttons or move sticks. Close using the on-screen button or Android Back.","Сырые события Android. Нажимай кнопки, двигай стики. Выход — экранная кнопка или системная кнопка «Назад»."));root.addView(help);
        ScrollView scroll=new ScrollView(a);status=new TextView(a);status.setTypeface(Typeface.MONOSPACE);status.setTextSize(13);scroll.addView(status);
        root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        Button close=new Button(a);close.setText(tr("Close","Закрыть"));close.setOnClickListener(v->dismiss());root.addView(close);
        setContentView(root);Window w=getWindow();
        if(w!=null)w.setLayout(Math.round(a.getResources().getDisplayMetrics().widthPixels*.68f),Math.round(a.getResources().getDisplayMetrics().heightPixels*.83f));
        refresh(true);
    }
    private void device(int id){
        if(deviceId!=id){deviceId=id;held.clear();axes="";lastKey="";}
    }
    private void refresh(boolean force){
        if(status==null)return;long now=android.os.SystemClock.uptimeMillis();
        if(!force&&now-lastRender<50)return;lastRender=now;
        InputDevice d=InputDevice.getDevice(deviceId);
        StringBuilder b=new StringBuilder(tr("Device: ","Устройство: ")).append(d==null?tr("Waiting for input","Ожидание ввода"):d.getName());
        b.append("\n").append(tr("Last key: ","Последняя кнопка: ")).append(lastKey);
        b.append("\n").append(tr("Held: ","Удерживаются: "));
        for(int k:held)b.append(KeyEvent.keyCodeToString(k).replace("KEYCODE_","")).append(' ');
        b.append("\n\n").append(axes);status.setText(b.toString());
    }
    @Override public boolean dispatchKeyEvent(KeyEvent e){
        if(!isPad(e.getSource()))return super.dispatchKeyEvent(e);
        device(e.getDeviceId());int code=e.getKeyCode();
        if(e.getAction()==KeyEvent.ACTION_DOWN)held.add(code);else if(e.getAction()==KeyEvent.ACTION_UP)held.remove(code);
        lastKey=KeyEvent.keyCodeToString(code)+" ("+code+") "+(e.getAction()==KeyEvent.ACTION_DOWN?"DOWN":"UP");
        refresh(true);return true;
    }
    @Override public boolean dispatchGenericMotionEvent(MotionEvent e){
        if(!isPad(e.getSource())||e.getActionMasked()!=MotionEvent.ACTION_MOVE)return super.dispatchGenericMotionEvent(e);
        if(pendingMotion!=null)pendingMotion.recycle();
        pendingMotion=MotionEvent.obtain(e);
        if(!motionQueued){motionQueued=true;ui.postDelayed(renderMotion,50);}
        return true;
    }
    private void updateAxes(MotionEvent e){
        device(e.getDeviceId());InputDevice d=e.getDevice();StringBuilder b=new StringBuilder();
        if(d!=null)for(InputDevice.MotionRange r:d.getMotionRanges()){
            if(!isPad(r.getSource()))continue;
            int axis=r.getAxis();
            b.append(MotionEvent.axisToString(axis)).append(": ").append(String.format(Locale.ROOT,"%+.3f",e.getAxisValue(axis)))
                .append(" [").append(r.getMin()).append(", ").append(r.getMax()).append("]\n");
        }
        axes=b.toString();refresh(true);
    }
    @Override protected void onStop(){
        ui.removeCallbacks(renderMotion);motionQueued=false;
        if(pendingMotion!=null){pendingMotion.recycle();pendingMotion=null;}
        held.clear();super.onStop();
    }
}
