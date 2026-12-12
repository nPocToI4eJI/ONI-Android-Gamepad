package oni.android.gamepad;

import org.json.JSONObject;
import org.json.JSONException;
import java.util.Arrays;
import java.util.Locale;

final class Config {
    static final int NONE=0, LEFT=1001, RIGHT=1002, ZOOM_OUT=1003, ZOOM_IN=1004, PRECISION=1005, LAYER=1006, MIDDLE=1007;
    static final String[] SOURCES={"A","B","X","Y","LB","RB","View","Menu","Guide","L3","R3","LT","RT","DpadUp","DpadRight","DpadDown","DpadLeft","StickLeft","StickRight","StickUp","StickDown"};
    static final String[] DEFAULTS={"MOUSE_LEFT","MOUSE_RIGHT","TAB","SPACE","ZOOM_OUT","ZOOM_IN","ESCAPE","ESCAPE","NONE","Q","SHIFT","MOUSE_RIGHT","MOUSE_LEFT","2","3","SPACE","1","A","D","W","S"};
    final int[] base=new int[SOURCES.length], shifted=new int[SOURCES.length];
    final float deadzone, cursorSpeed, cameraThreshold, triggerThreshold, precision, curvePower;
    final int tickMs, zoomMs;
    final float wheelScale, wheelOpacity;
    final int[] chordButtons=new int[3];
    static final String[] CHORD_KEYS={"toolsChord","overlaysChord","buildChord"};
    static final String[] CHORD_OPTIONS={"NONE","A","B","X","Y","LB","RB","Menu","Guide","L3","R3","LT","RT"};
    final boolean swapABXY, invertX, invertY, radialChords;
    final String language;
    final Radial radial;
    final int[] outputActions;
    final JSONObject json;

    static JSONObject defaults() throws JSONException {
        JSONObject o=new JSONObject(), b=new JSONObject(), s=new JSONObject();
        o.put("schema",1).put("language","auto").put("swapABXY",false).put("radialChords",true).put("toolsChord","LB").put("overlaysChord","RB").put("buildChord","LT").put("wheelScale",1.0).put("wheelOpacity",0.9).put("cursorDeadzone",0.15).put("cursorSpeed",1200)
         .put("cameraThreshold",0.50).put("triggerThreshold",0.30).put("precisionMultiplier",0.30)
         .put("cursorCurve",2.0).put("invertCursorX",false).put("invertCursorY",false).put("tickMs",33).put("zoomIntervalMs",100);
        for(int i=0;i<SOURCES.length;i++) b.put(SOURCES[i],DEFAULTS[i]);
        o.put("bindings",b).put("shiftedBindings",s).put("radial",Radial.defaults());
        return o;
    }
    static Config parse(String text) throws JSONException {
        if(text==null || text.trim().isEmpty()) return new Config(defaults());
        if(text.length()>24000) throw new JSONException("Profile exceeds 24000 characters");
        return new Config(new JSONObject(text));
    }
    private Config(JSONObject in) throws JSONException {
        JSONObject d=defaults();
        java.util.Iterator<String> it=in.keys();
        while(it.hasNext()) {
            String name=it.next();
            // v0.3.1 experimental flag is obsolete. Preserve all other user settings.
            if(name.equals("dragHoverFix")) continue;
            if(!d.has(name)) throw new JSONException("Unknown option: "+name);
            if(!name.equals("bindings")&&!name.equals("shiftedBindings")) d.put(name,in.get(name));
        }
        if(d.getInt("schema")!=1) throw new JSONException("Unsupported schema");
        language=d.getString("language");
        if(!language.equals("auto")&&!language.equals("ru")&&!language.equals("en")) throw new JSONException("language: auto, ru or en");
        radialChords=bool(d,"radialChords"); swapABXY=bool(d,"swapABXY"); invertX=bool(d,"invertCursorX"); invertY=bool(d,"invertCursorY");
        wheelScale=number(d,"wheelScale",0.65,1.10);wheelOpacity=number(d,"wheelOpacity",0.35,1.0);
        for(int g=0;g<CHORD_KEYS.length;g++){
            String v=d.getString(CHORD_KEYS[g]);
            if(!Arrays.asList(CHORD_OPTIONS).contains(v))throw new JSONException("Invalid chord button: "+v);
            chordButtons[g]=v.equals("NONE")?-1:Arrays.asList(SOURCES).indexOf(v);
            for(int j=0;j<g;j++)if(chordButtons[g]>=0&&chordButtons[g]==chordButtons[j])throw new JSONException("Duplicate radial chord: "+v);
        }
        deadzone=number(d,"cursorDeadzone",0,0.6); cursorSpeed=number(d,"cursorSpeed",100,3000);
        cameraThreshold=number(d,"cameraThreshold",0.15,0.9); triggerThreshold=number(d,"triggerThreshold",0.05,0.95);
        precision=number(d,"precisionMultiplier",0.1,1); curvePower=number(d,"cursorCurve",1,3);
        tickMs=integer(d,"tickMs",16,100); zoomMs=integer(d,"zoomIntervalMs",60,500);
        JSONObject b=d.getJSONObject("bindings"), s=d.getJSONObject("shiftedBindings");
        for(String group:new String[]{"bindings","shiftedBindings"}) if(in.has(group)){
            JSONObject from=in.getJSONObject(group), to=d.getJSONObject(group);
            java.util.Iterator<String> names=from.keys();
            while(names.hasNext()){
                String n=names.next();
                if(!Arrays.asList(SOURCES).contains(n)) throw new JSONException("Unknown input: "+n);
                to.put(n,from.getString(n));
            }
        }
        for(int i=0;i<SOURCES.length;i++) {
            base[i]=action(b.getString(SOURCES[i]));
            shifted[i]=s.has(SOURCES[i])?action(s.getString(SOURCES[i])):base[i];
            if(shifted[i]==LAYER && base[i]!=LAYER) throw new JSONException("LAYER must be assigned in bindings: "+SOURCES[i]);
            if(base[i]==LAYER && shifted[i]!=LAYER) throw new JSONException("LAYER cannot change in shiftedBindings");
        }
        for(int i=0;i<SOURCES.length;i++){
            if((base[i]>=Radial.TOOLS||shifted[i]>=Radial.TOOLS)&&(i>=11||i==6))
                throw new JSONException("Radial menu requires a held physical button, not View or an axis: "+SOURCES[i]);
        }
        radial=new Radial(d.getJSONObject("radial"));
        outputActions=collectOutputs(base,shifted,radial);
        d.put("radial",radial.json());
        json=d;
    }
    // Built once per profile, not once per controller event. TreeSet maintains
    // the previous ascending order and deduplicates shared bindings.
    static boolean isOutput(int a){
        return (a>0&&a<1000)||a==LEFT||a==RIGHT||a==MIDDLE;
    }
    private static int[] collectOutputs(int[] base,int[] shifted,Radial radial){
        java.util.TreeSet<Integer> set=new java.util.TreeSet<>();
        for(int[] group:new int[][]{base,shifted})for(int a:group)if(isOutput(a))set.add(a);
        for(int[] group:radial.codes)for(int a:group)if(isOutput(a))set.add(a);
        int[] out=new int[set.size()];int i=0;
        for(int a:set)out[i++]=a;
        return out;
    }
    // Analog motion within the same digital region needs only cursor updates.
    int digitalRegion(int axis,float value){
        if(axis==0||axis==1)return value < -cameraThreshold?-1:value>cameraThreshold?1:0;
        if(axis==4||axis==5)return value>triggerThreshold?1:0;
        return 0;
    }
    private static boolean bool(JSONObject o,String k) throws JSONException {
        Object v=o.get(k); if(!(v instanceof Boolean)) throw new JSONException(k+" must be true or false"); return (Boolean)v;
    }
    private static float number(JSONObject o,String k,double lo,double hi) throws JSONException {
        Object raw=o.get(k); if(!(raw instanceof Number)) throw new JSONException(k+" must be a number");
        double v=((Number)raw).doubleValue();
        if(Double.isNaN(v)||Double.isInfinite(v)||v<lo||v>hi) throw new JSONException(k+" must be "+lo+".."+hi);
        return (float)v;
    }
    private static int integer(JSONObject o,String k,int lo,int hi) throws JSONException {
        float v=number(o,k,lo,hi); if(v!=(int)v) throw new JSONException(k+" must be an integer"); return (int)v;
    }
    static int action(String value) throws JSONException {
        String v=value.trim().toUpperCase(Locale.ROOT);
        if(v.length()==1 && (v.charAt(0)>='A'&&v.charAt(0)<='Z'||v.charAt(0)>='0'&&v.charAt(0)<='9')) return v.charAt(0);
        if(v.matches("F([1-9]|1[0-2])")) return 289+Integer.parseInt(v.substring(1));
        if(v.matches("KP_[0-9]")) return 320+v.charAt(3)-'0';
        switch(v){
            case "RADIAL_TOOLS":return Radial.TOOLS; case "RADIAL_OVERLAYS":return Radial.OVERLAYS; case "RADIAL_BUILD":return Radial.BUILD;
            case "NONE":return NONE; case "MOUSE_LEFT":return LEFT; case "MOUSE_RIGHT":return RIGHT; case "MOUSE_MIDDLE":return MIDDLE;
            case "ZOOM_OUT":return ZOOM_OUT; case "ZOOM_IN":return ZOOM_IN; case "PRECISION":return PRECISION; case "LAYER":return LAYER;
            case "SPACE":return 32; case "ESCAPE":return 256; case "ENTER":return 257; case "TAB":return 258;
            case "BACKSPACE":return 259; case "DELETE":return 261; case "RIGHT":return 262; case "LEFT":return 263; case "DOWN":return 264; case "UP":return 265;
            case "PAGE_UP":return 266; case "PAGE_DOWN":return 267; case "HOME":return 268; case "END":return 269;
            case "SHIFT":return 340; case "CTRL":return 341; case "ALT":return 342; case "MINUS":return 45; case "EQUAL":return 61;
            case "KP_ADD":return 334; case "KP_SUBTRACT":return 333; case "COMMA":return 44; case "PERIOD":return 46;
            default:throw new JSONException("Unknown action: "+value);
        }
    }
    void resolve(boolean[] active,boolean[] wanted){
        boolean layer=false;
        for(int i=0;i<active.length;i++)if(active[i]&&base[i]==LAYER)layer=true;
        Arrays.fill(wanted,false);
        for(int i=0;i<active.length;i++)if(active[i])wanted[(layer?shifted:base)[i]]=true;
    }
    int chordAction(int button,boolean viewPending){
        if(!radialChords||!viewPending)return NONE;
        for(int g=0;g<chordButtons.length;g++)if(button>=0&&chordButtons[g]==button)return Radial.TOOLS+g;
        return NONE;
    }
    int physicalIndex(int i){return swapABXY&&i>=0&&i<4?i^1:i;}
    float curve(float v){
        float a=Math.abs(v); if(a<=deadzone) return 0f;
        return Math.copySign((float)Math.pow((a-deadzone)/(1-deadzone),curvePower),v);
    }
    boolean isRussian(){return language.equals("ru")||language.equals("auto")&&Locale.getDefault().getLanguage().equals("ru");}
    String pretty() throws JSONException{return json.toString(2);}
}
