package oni.android.gamepad;

public final class ConfigTest {
    private static void check(boolean condition,String name){if(!condition)throw new AssertionError(name);}
    private static void bad(String json)throws Exception{
        try{Config.parse(json);throw new AssertionError("Invalid input accepted: "+json);}
        catch(org.json.JSONException expected){}
    }
    public static void main(String[] args)throws Exception{
        Config d=Config.parse(null);
        Config migrated=Config.parse("{\"dragHoverFix\":false,\"cursorSpeed\":800,\"bindings\":{\"R3\":\"LAYER\"}}");
        check(migrated.cursorSpeed==800&&migrated.base[10]==Config.LAYER&&!migrated.json.has("dragHoverFix"),"migrate experimental profile without data loss");
        check(d.base[0]==Config.LEFT&&d.base[1]==Config.RIGHT,"defaults A/B");
        check(d.base[11]==Config.RIGHT&&d.base[12]==Config.LEFT,"default triggers");
        check(d.base[17]==65&&d.base[18]==68&&d.base[19]==87&&d.base[20]==83,"camera");
        check(d.physicalIndex(0)==0&&d.physicalIndex(3)==3,"HID identity");
        check(d.curve(.10f)==0&&d.curve(-1)==-1&&d.curve(1)==1,"deadzone and endpoints");
        check(Math.abs(d.curve(.575f)-.25f)<.001f,"quadratic response");
        Config s=Config.parse("{\"swapABXY\":true,\"bindings\":{\"R3\":\"LAYER\",\"L3\":\"PRECISION\"},\"shiftedBindings\":{\"A\":\"F1\"}}");
        check(s.physicalIndex(0)==1&&s.physicalIndex(1)==0&&s.physicalIndex(2)==3&&s.physicalIndex(3)==2&&s.physicalIndex(4)==4,"Nintendo swap");
        check(s.base[9]==Config.PRECISION&&s.shifted[1]==Config.RIGHT,"partial overrides");
        boolean[] active=new boolean[Config.SOURCES.length],want=new boolean[Radial.COUNT];
        active[0]=true;active[12]=true;d.resolve(active,want);
        check(want[Config.LEFT],"overlapping A/RT");
        active[0]=false;d.resolve(active,want);check(want[Config.LEFT],"RT keeps click");
        active[12]=false;d.resolve(active,want);check(!want[Config.LEFT],"release last input");
        active[0]=true;active[10]=true;s.resolve(active,want);check(want[290]&&!want[Config.LEFT],"shifted A");
        active[10]=false;s.resolve(active,want);check(want[Config.LEFT]&&!want[290],"release layer");
        Config round=Config.parse(s.pretty());check(round.swapABXY&&round.shifted[0]==290,"JSON roundtrip");
        bad("{\"cursorSpeed\":0}");bad("{\"cursorDeadzone\":1}");bad("{\"tickMs\":33.5}");
        bad("{\"swapABXY\":\"true\"}");bad("{\"bindings\":{\"A\":\"UNKNOWN\"}}");
        bad("{\"shiftedBindings\":{\"A\":\"LAYER\"}}");bad("{\"schema\":2}");bad("{\"typo\":1}");
        check(Radial.sector(0,0)==-1&&Radial.sector(.2f,.2f)==-1,"radial neutral");
        float[][] dirs={{0,-1},{1,-1},{1,0},{1,1},{0,1},{-1,1},{-1,0},{-1,-1}};
        for(int i=0;i<8;i++)check(Radial.sector(dirs[i][0],dirs[i][1])==i,"radial direction "+i);
        check(Radial.sector(Float.NaN,0)==-1,"radial invalid axis");
        check(d.radialChords&&d.chordAction(4,true)==Radial.TOOLS&&d.chordAction(5,true)==Radial.OVERLAYS,"View bumper chords");
        check(d.chordAction(4,false)==Config.NONE&&d.chordAction(9,true)==Config.NONE&&d.chordAction(10,true)==Config.NONE,"single buttons and stick clicks unchanged");
        check(Config.parse("{\"radialChords\":false}").chordAction(4,true)==Config.NONE,"chords can be disabled");
        check(s.base[9]==Config.PRECISION&&s.base[10]==Config.LAYER&&s.chordAction(5,true)==Radial.OVERLAYS,"existing layer and precision coexist with chords");
        check(d.radial.codes[0][0]==71&&d.radial.codes[1][7]==297,"default radial shortcuts");
        Config wheel=Config.parse("{\"bindings\":{\"L3\":\"RADIAL_TOOLS\",\"R3\":\"RADIAL_OVERLAYS\"}}");
        check(wheel.base[9]==Radial.TOOLS&&wheel.base[10]==Radial.OVERLAYS,"opt-in radial bindings");
        active[0]=false;active[9]=true;wheel.resolve(active,want);check(want[Radial.TOOLS],"radial action resolution");
        org.json.JSONObject changed=new org.json.JSONObject(wheel.pretty());
        changed.getJSONObject("radial").getJSONArray("tools").getJSONObject(0).put("key","B").put("label","Copy");
        Config custom=Config.parse(changed.toString());
        check(custom.radial.codes[0][0]==66&&custom.radial.label(0,0,true).equals("Copy"),"custom sector");
        check(Config.parse(custom.pretty()).radial.label(0,0,false).equals("Copy"),"radial roundtrip");
        bad("{\"bindings\":{\"View\":\"RADIAL_TOOLS\"}}");
        bad("{\"bindings\":{\"RT\":\"RADIAL_OVERLAYS\"}}");
        bad("{\"radial\":{\"tools\":[]}}");
        changed.getJSONObject("radial").getJSONArray("tools").getJSONObject(0).put("key","MOUSE_LEFT");
        bad(changed.toString());
        check(d.radial.codes[2][0]==49&&d.radial.codes[2][7]==56,"build wheel keys");
        check(d.chordAction(11,true)==Radial.BUILD&&d.chordAction(11,false)==Config.NONE,"View LT build chord");
        Config reassigned=Config.parse("{\"toolsChord\":\"X\",\"overlaysChord\":\"NONE\",\"buildChord\":\"RT\",\"wheelScale\":0.8,\"wheelOpacity\":0.6}");
        check(reassigned.chordAction(2,true)==Radial.TOOLS&&reassigned.chordAction(5,true)==Config.NONE&&reassigned.chordAction(12,true)==Radial.BUILD,"custom chords");
        check(Math.abs(reassigned.wheelScale-.8f)<.001f&&Math.abs(reassigned.wheelOpacity-.6f)<.001f,"wheel appearance");
        check(Config.parse(reassigned.pretty()).chordAction(12,true)==Radial.BUILD,"chord roundtrip");
        org.json.JSONObject old=new org.json.JSONObject(d.pretty());
        old.getJSONObject("radial").remove("build");old.remove("buildChord");
        check(Config.parse(old.toString()).radial.codes[2][0]==49,"migration from two wheels");
        bad("{\"toolsChord\":\"RB\"}");bad("{\"buildChord\":\"View\"}");bad("{\"wheelOpacity\":0.1}");bad("{\"wheelScale\":2}");
        check(d.digitalRegion(2,1)==0&&d.digitalRegion(3,-1)==0,"cursor axes do not change digital region");
        check(d.digitalRegion(0,-.8f)==-1&&d.digitalRegion(0,-.5f)==0&&d.digitalRegion(1,.51f)==1,"camera regions");
        check(d.digitalRegion(4,.3f)==0&&d.digitalRegion(5,.31f)==1,"trigger regions");
        for(Config profile:new Config[]{d,s,wheel,custom,reassigned}){
            int last=0;
            for(int action:profile.outputActions){check(Config.isOutput(action)&&action>last,"sparse outputs sorted and unique");last=action;}
            for(int[] group:new int[][]{profile.base,profile.shifted})for(int action:group)
                if(Config.isOutput(action))check(java.util.Arrays.binarySearch(profile.outputActions,action)>=0,"binding output present");
            for(int[] group:profile.radial.codes)for(int action:group)
                if(Config.isOutput(action))check(java.util.Arrays.binarySearch(profile.outputActions,action)>=0,"radial output present");
        }
        check(d.outputActions.length<64,"bounded digital scan");
        System.out.println("Config, radial and input optimization regression tests passed");
    }
}
