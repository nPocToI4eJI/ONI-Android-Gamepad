package oni.android.gamepad;

import org.json.JSONArray;
import org.json.JSONObject;
import org.json.JSONException;

final class Radial {
    static final int TOOLS=1008, OVERLAYS=1009, BUILD=1010, COUNT=1011;
    static final String[] GROUPS={"tools","overlays","build"};
    static final String[] DIRECTIONS={"↑","↗","→","↘","↓","↙","←","↖"};
    static final String[][] KEYS={{"G","C","X","P","K","M","N","T"},{"F1","F2","F3","F4","F5","F6","F7","F8"},{"1","2","3","4","5","6","7","8"}};
    static final String[][] EN={{"Dig","Cancel","Deconstruct","Priority","Sweep","Mop","Wrangle","Attack"},{"Oxygen","Power","Temperature","Materials","Light","Liquid pipes","Gas pipes","Decor"},{"Base","Oxygen","Power","Food","Plumbing","Ventilation","Refinement","Medicine"}};
    static final String[][] RU={{"Копание","Отмена","Демонтаж","Приоритет","Уборка","Мытьё","Поимка","Атака"},{"Кислород","Энергия","Температура","Материалы","Свет","Жидкости","Газы","Декор"},{"База","Кислород","Энергия","Пища","Сантехника","Вентиляция","Переработка","Медицина"}};
    final int[][] codes=new int[GROUPS.length][8];
    final String[][] keys=new String[GROUPS.length][8],labels=new String[GROUPS.length][8];
    static JSONObject defaults()throws JSONException{
        JSONObject root=new JSONObject();
        for(int g=0;g<GROUPS.length;g++){
            JSONArray a=new JSONArray();
            for(int i=0;i<8;i++)a.put(new JSONObject().put("key",KEYS[g][i]).put("label",""));
            root.put(GROUPS[g],a);
        }
        return root;
    }
    Radial(JSONObject source)throws JSONException{
        java.util.Iterator<String> names=source.keys();
        while(names.hasNext()){String n=names.next();if(!java.util.Arrays.asList(GROUPS).contains(n))throw new JSONException("Unknown radial menu: "+n);}
        JSONObject d=defaults();
        for(int g=0;g<GROUPS.length;g++){
            JSONArray a=source.has(GROUPS[g])?source.getJSONArray(GROUPS[g]):d.getJSONArray(GROUPS[g]);
            if(a.length()!=8)throw new JSONException("Radial menu requires 8 sectors: "+GROUPS[g]);
            for(int i=0;i<8;i++){
                JSONObject o=a.getJSONObject(i);
                java.util.Iterator<String> fields=o.keys();while(fields.hasNext()){String f=fields.next();if(!f.equals("key")&&!f.equals("label"))throw new JSONException("Unknown sector field: "+f);}
                String k=o.getString("key").trim().toUpperCase(java.util.Locale.ROOT);
                int code=Config.action(k);
                if(code>=1000||code==340||code==341||code==342)throw new JSONException("Radial sectors require a single keyboard key or NONE");
                String label=o.optString("label","").trim();
                if(label.length()>24)throw new JSONException("Radial label exceeds 24 characters");
                codes[g][i]=code;keys[g][i]=k;labels[g][i]=label;
            }
        }
    }
    JSONObject json()throws JSONException{
        JSONObject r=new JSONObject();
        for(int g=0;g<GROUPS.length;g++){JSONArray a=new JSONArray();for(int i=0;i<8;i++)a.put(new JSONObject().put("key",keys[g][i]).put("label",labels[g][i]));r.put(GROUPS[g],a);}
        return r;
    }
    String label(int g,int i,boolean ru){
        if(!labels[g][i].isEmpty())return labels[g][i];
        if(keys[g][i].equals(KEYS[g][i]))return (ru?RU:EN)[g][i];
        return keys[g][i].equals("NONE")?(ru?"Пусто":"Empty"):keys[g][i];
    }
    // Screen coordinates: +Y points downward. North=0, clockwise.
    static int sector(float x,float y){
        if(Float.isNaN(x)||Float.isNaN(y)||Float.isInfinite(x)||Float.isInfinite(y)||x*x+y*y<.45f*.45f)return -1;
        double angle=Math.atan2(x,-y);
        return ((int)Math.floor(angle/(Math.PI/4)+.5)+8)%8;
    }
}
