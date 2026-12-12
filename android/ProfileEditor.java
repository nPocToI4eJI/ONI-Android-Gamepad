package oni.android.gamepad;

import android.app.Activity;
import android.app.AlertDialog;
import android.graphics.Typeface;
import android.text.InputType;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;
import org.json.JSONObject;
import org.json.JSONArray;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;

final class ProfileEditor {
    private static final String[] NUM={"cursorSpeed","cursorDeadzone","cameraThreshold","triggerThreshold","precisionMultiplier","cursorCurve","tickMs","zoomIntervalMs","wheelScale","wheelOpacity"};
    private static final String[] BOOL={"swapABXY","invertCursorX","invertCursorY","radialChords"};
    private final Activity a;
    private final Consumer<Config> save;
    private final Runnable dismissed;
    private final boolean ru;
    private final ArrayList<String> actions=new ArrayList<>();
    private final Map<String,EditText> numbers=new LinkedHashMap<>();
    private final Map<String,CheckBox> checks=new LinkedHashMap<>();
    private final Map<String,Spinner> base=new LinkedHashMap<>(), shift=new LinkedHashMap<>();
    private final Spinner[][] radialKeys=new Spinner[Radial.GROUPS.length][8];
    private final EditText[][] radialLabels=new EditText[Radial.GROUPS.length][8];
    private final Spinner[] chordSelectors=new Spinner[Radial.GROUPS.length];
    private Runnable refreshTabs;
    private FrameLayout root;
    private AlertDialog dialog;
    private EditText raw;
    private Spinner language;
    private Config draft;
    private boolean jsonMode;
    private int selectedTab;

    ProfileEditor(Activity activity,Config config,Consumer<Config> save,Runnable dismissed){
        a=activity;draft=config;this.save=save;this.dismissed=dismissed;ru=config.isRussian();
        String[] common={"NONE","MOUSE_LEFT","MOUSE_RIGHT","MOUSE_MIDDLE","ZOOM_OUT","ZOOM_IN","PRECISION","LAYER","RADIAL_TOOLS","RADIAL_OVERLAYS","RADIAL_BUILD","SPACE","ESCAPE","ENTER","TAB","SHIFT","CTRL","ALT","BACKSPACE","DELETE","LEFT","RIGHT","UP","DOWN","PAGE_UP","PAGE_DOWN","HOME","END","MINUS","EQUAL","COMMA","PERIOD","KP_ADD","KP_SUBTRACT"};
        for(String s:common)actions.add(s);
        for(char c='A';c<='Z';c++)actions.add(String.valueOf(c));
        for(int i=0;i<10;i++){actions.add(String.valueOf(i));actions.add("KP_"+i);}
        for(int i=1;i<=12;i++)actions.add("F"+i);
    }
    private String tr(String en,String russian){return ru?russian:en;}
    private int dp(int n){return Math.round(n*a.getResources().getDisplayMetrics().density);}
    private LinearLayout vertical(){LinearLayout l=new LinearLayout(a);l.setOrientation(LinearLayout.VERTICAL);return l;}
    private void label(LinearLayout p,String text,boolean bold){
        TextView t=new TextView(a);t.setText(text);t.setPadding(0,dp(8),0,dp(3));
        if(bold)t.setTypeface(null,Typeface.BOLD);p.addView(t);
    }
    private String actionLabel(String v){
        switch(v){
            case "auto":return tr("System language","Язык системы");
            case "ru":return "Русский"; case "en":return "English";
            case "NONE":return tr("No action","Без действия");
            case "INHERIT":return tr("Same as main","Как в основной раскладке");
            case "MOUSE_LEFT":return tr("Left mouse button","Левая кнопка мыши");
            case "MOUSE_RIGHT":return tr("Right mouse button","Правая кнопка мыши");
            case "MOUSE_MIDDLE":return tr("Middle mouse button","Средняя кнопка мыши");
            case "ZOOM_OUT":return tr("Zoom out","Отдаление");
            case "ZOOM_IN":return tr("Zoom in","Приближение");
            case "PRECISION":return tr("Precision cursor","Точный курсор");
            case "LAYER":return tr("Hold alternate layer","Удержание второго слоя");
            case "RADIAL_TOOLS":return tr("Tools wheel","Круг инструментов");
            case "RADIAL_OVERLAYS":return tr("Overlays wheel","Круг слоёв");
            case "RADIAL_BUILD":return tr("Build wheel","Круг строительства");
            case "SPACE":return tr("Space","Пробел");
            case "ESCAPE":return "Esc";
            case "BACKSPACE":return "Backspace";
            case "DELETE":return "Delete";
            case "LEFT":return tr("Left arrow","Стрелка влево");
            case "RIGHT":return tr("Right arrow","Стрелка вправо");
            case "UP":return tr("Up arrow","Стрелка вверх");
            case "DOWN":return tr("Down arrow","Стрелка вниз");
            case "PAGE_UP":return "Page Up";case "PAGE_DOWN":return "Page Down";
            case "KP_ADD":return tr("Numpad +","Цифровой блок +");
            case "KP_SUBTRACT":return tr("Numpad −","Цифровой блок −");
            case "MINUS":return "−";case "EQUAL":return "=";case "COMMA":return ",";case "PERIOD":return ".";
            default:return v.startsWith("KP_")?tr("Numpad ","Цифровой блок ")+v.substring(3):v;
        }
    }
    private String sourceLabel(String v){
        switch(v){
            case "DpadUp":return tr("D-pad ↑","Крестовина ↑");
            case "DpadDown":return tr("D-pad ↓","Крестовина ↓");
            case "DpadLeft":return tr("D-pad ←","Крестовина ←");
            case "DpadRight":return tr("D-pad →","Крестовина →");
            case "StickUp":return tr("Left stick ↑","Левый стик ↑");
            case "StickDown":return tr("Left stick ↓","Левый стик ↓");
            case "StickLeft":return tr("Left stick ←","Левый стик ←");
            case "StickRight":return tr("Left stick →","Левый стик →");
            case "View":return tr("View (tap)","View (короткое)");
            default:return v;
        }
    }
    private Spinner spinner(LinearLayout p,String title,ArrayList<String> list,String value){
        LinearLayout row=new LinearLayout(a);row.setOrientation(LinearLayout.HORIZONTAL);row.setGravity(android.view.Gravity.CENTER_VERTICAL);
        TextView t=new TextView(a);t.setText(title);t.setTextSize(13);row.setMinimumHeight(dp(42));row.addView(t,new LinearLayout.LayoutParams(0,-2,1));
        Spinner s=new Spinner(a,Spinner.MODE_DROPDOWN);
        ArrayAdapter<String> adapter=new ArrayAdapter<String>(a,android.R.layout.simple_spinner_item,list){
            @Override public View getView(int pos,View recycled,ViewGroup parent){
                View v=super.getView(pos,recycled,parent);((TextView)v).setText(actionLabel(getItem(pos)));return v;
            }
            @Override public View getDropDownView(int pos,View recycled,ViewGroup parent){
                View v=super.getDropDownView(pos,recycled,parent);((TextView)v).setText(actionLabel(getItem(pos)));return v;
            }
        };
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);s.setAdapter(adapter);
        int i=list.indexOf(value.trim().toUpperCase(Locale.ROOT));if(i<0)i=list.indexOf(value);
        s.setSelection(Math.max(0,i));row.addView(s,new LinearLayout.LayoutParams(0,-2,1));p.addView(row);
        return s;
    }
    private View form()throws Exception{
        numbers.clear();checks.clear();base.clear();shift.clear();
        JSONObject j=draft.json;
        LinearLayout outer=vertical();
        LinearLayout tabs=new LinearLayout(a);outer.addView(tabs);
        FrameLayout content=new FrameLayout(a);outer.addView(content,new LinearLayout.LayoutParams(-1,0,1));
        String[] names={tr("General","Общие"),tr("Buttons","Кнопки"),tr("Layer","Слой"),tr("Wheels","Круги"),tr("Profiles","Профили")};
        ScrollView[] pages=new ScrollView[5];LinearLayout[] panels=new LinearLayout[5];Button[] nav=new Button[5];
        for(int i=0;i<5;i++){
            pages[i]=new ScrollView(a);pages[i].setFillViewport(true);panels[i]=vertical();
            panels[i].setPadding(dp(16),dp(4),dp(16),dp(8));pages[i].addView(panels[i]);
            content.addView(pages[i],new FrameLayout.LayoutParams(-1,-1));
            nav[i]=new Button(a);nav[i].setText(names[i]);nav[i].setTextSize(11);nav[i].setAllCaps(false);
            nav[i].setMinWidth(0);nav[i].setMinimumWidth(0);nav[i].setPadding(dp(2),0,dp(2),0);
            tabs.addView(nav[i],new LinearLayout.LayoutParams(0,dp(40),1));
        }
        Runnable refresh=()->{for(int i=0;i<5;i++){pages[i].setVisibility(i==selectedTab?View.VISIBLE:View.GONE);nav[i].setEnabled(i!=selectedTab);}};
        refreshTabs=refresh;
        for(int i=0;i<5;i++){final int index=i;nav[i].setOnClickListener(v->{selectedTab=index;refresh.run();});}refresh.run();
        LinearLayout p=panels[0];
        label(p,tr("Hold View for settings. Tap View for its assigned key. Press View then a chord button to open a wheel.","Удерживай View для настроек. Короткое нажатие — назначенная клавиша. View, затем кнопка комбинации — круговое меню."),false);
        label(p,tr("D-pad: focus · A: select · B: cancel · LB/RB: tabs · X: save","Крестовина: фокус · A: выбрать · B: отмена · LB/RB: вкладки · X: сохранить"),false);
        Button diagnostic=new Button(a);diagnostic.setText(tr("Controller test","Тест геймпада"));p.addView(diagnostic);
        diagnostic.setOnClickListener(v->new ControllerTest(a,ru).show());
        label(p,tr("Cursor and controller","Курсор и контроллер"),true);
        label(p,tr("Language changes take effect after Save and reopening settings.","Изменение языка применяется после сохранения и повторного открытия настроек."),false);
        ArrayList<String> langs=new ArrayList<>();langs.add("auto");langs.add("ru");langs.add("en");
        language=spinner(p,tr("Language","Язык"),langs,j.getString("language"));
        String[] titles={tr("Cursor speed (px/s)","Скорость курсора (пикс./с)"),tr("Cursor deadzone","Мёртвая зона курсора"),tr("Camera threshold","Порог стика камеры"),tr("Trigger threshold","Порог курков"),tr("Precision multiplier","Множитель точности"),tr("Cursor curve","Кривая курсора"),tr("Update interval (ms)","Интервал обновления (мс)"),tr("Zoom interval (ms)","Интервал зума (мс)"),tr("Wheel size (0.65–1.10)","Размер круга (0.65–1.10)"),tr("Wheel opacity (0.35–1.0)","Непрозрачность (0.35–1.0)")};
        for(int i=0;i<NUM.length;i++){
            LinearLayout row=new LinearLayout(a);row.setGravity(android.view.Gravity.CENTER_VERTICAL);
            TextView t=new TextView(a);t.setText(titles[i]);row.addView(t,new LinearLayout.LayoutParams(0,-2,2));
            EditText e=new EditText(a);e.setSingleLine(true);e.setTextSize(15);
            e.setInputType(InputType.TYPE_CLASS_NUMBER|InputType.TYPE_NUMBER_FLAG_DECIMAL);
            e.setText(String.valueOf(j.get(NUM[i])));row.addView(e,new LinearLayout.LayoutParams(0,-2,1));p.addView(row);numbers.put(NUM[i],e);
        }
        String[] flags={tr("Swap A/B and X/Y (Nintendo layout)","Поменять A/B и X/Y (Nintendo)"),tr("Invert cursor X","Инверсия курсора X"),tr("Invert cursor Y","Инверсия курсора Y"),tr("View + selected buttons: radial menus","View + выбранные кнопки: круговые меню")};
        for(int i=0;i<BOOL.length;i++){CheckBox c=new CheckBox(a);c.setText(flags[i]);c.setChecked(j.getBoolean(BOOL[i]));p.addView(c);checks.put(BOOL[i],c);}
        p=panels[1];
        label(p,tr("Keyboard/mouse outputs use the game's own key bindings.","Действия клавиатуры зависят от назначений в самой игре."),false);
        JSONObject b=j.getJSONObject("bindings"),s=j.getJSONObject("shiftedBindings");
        for(String input:Config.SOURCES)base.put(input,spinner(p,sourceLabel(input),actions,b.getString(input)));
        LinearLayout extra=panels[2];
        label(extra,tr("Assign LAYER to a held button in the main profile. INHERIT uses the main action.","Назначь LAYER удерживаемой кнопке в основной раскладке. INHERIT — основное действие."),false);
        ArrayList<String> secondary=new ArrayList<>();secondary.add("INHERIT");secondary.addAll(actions);
        for(String input:Config.SOURCES)shift.put(input,spinner(extra,sourceLabel(input),secondary,s.optString(input,"INHERIT")));
        p=panels[3];
        label(p,tr("Press View first, then the selected button before settings opens. Aim with right stick and release either input. Center cancels.","Зажми View, затем выбранную кнопку до открытия настроек. Выбери правым стиком и отпусти любую кнопку комбинации. Центр — отмена."),false);
        ArrayList<String> chordOptions=new ArrayList<>(java.util.Arrays.asList(Config.CHORD_OPTIONS));
        String[] chordTitles={tr("View + tools","View + инструменты"),tr("View + overlays","View + слои"),tr("View + build","View + строительство")};
        for(int g=0;g<Radial.GROUPS.length;g++)chordSelectors[g]=spinner(p,chordTitles[g],chordOptions,j.getString(Config.CHORD_KEYS[g]));
        ArrayList<String> sectorKeys=new ArrayList<>(actions);
        sectorKeys.removeAll(java.util.Arrays.asList("MOUSE_LEFT","MOUSE_RIGHT","MOUSE_MIDDLE","ZOOM_OUT","ZOOM_IN","PRECISION","LAYER","RADIAL_TOOLS","RADIAL_OVERLAYS","RADIAL_BUILD","SHIFT","CTRL","ALT"));
        for(int g=0;g<Radial.GROUPS.length;g++){
            label(p,g==0?tr("Tools","Инструменты"):g==1?tr("Overlays","Информационные слои"):tr("Build","Строительство"),true);
            for(int i=0;i<8;i++){
                String name=draft.radial.label(g,i,ru);
                radialKeys[g][i]=spinner(p,Radial.DIRECTIONS[i]+" "+name,sectorKeys,draft.radial.keys[g][i]);
                EditText e=new EditText(a);e.setSingleLine(true);e.setTextSize(13);e.setHint(tr("Custom label (optional)","Своя подпись (необязательно)"));
                e.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(24)});
                e.setText(draft.radial.labels[g][i]);p.addView(e);radialLabels[g][i]=e;
            }
        }
        p=panels[4];
        label(p,tr("Presets replace the draft profile. Save to apply, Cancel to keep your old profile.","Шаблон заменяет черновик профиля. Сохрани для применения или нажми «Отмена»."),false);
        preset(p,tr("Classic / defaults","Классический / по умолчанию"),"{}");
        preset(p,tr("Precision + alternate layer","Точный курсор + второй слой"),"{\"bindings\":{\"L3\":\"PRECISION\",\"R3\":\"LAYER\"},\"shiftedBindings\":{\"A\":\"F1\",\"B\":\"F2\",\"X\":\"F3\",\"Y\":\"F4\"}}");
        preset(p,tr("Slow cursor / building","Медленный курсор / строительство"),"{\"cursorSpeed\":800,\"bindings\":{\"L3\":\"PRECISION\",\"R3\":\"SHIFT\"}}");
        preset(p,tr("Nintendo button swap","Обмен кнопок Nintendo"),"{\"swapABXY\":true}");
        return outer;
    }
    private void preset(LinearLayout p,String title,String json){
        Button b=new Button(a);b.setAllCaps(false);b.setText(title);p.addView(b);
        b.setOnClickListener(v->new AlertDialog.Builder(a).setMessage(tr("Replace the current draft with this preset?","Заменить текущий черновик этим шаблоном?"))
            .setNegativeButton(tr("Cancel","Отмена"),null).setPositiveButton(tr("Apply","Применить"),(d,w)->{
                try{JSONObject j=new JSONObject(json);j.put("language",language==null?draft.json.getString("language"):String.valueOf(language.getSelectedItem()));draft=Config.parse(j.toString());render();}catch(Exception e){error(e);}
            }).show());
    }
    private Config collect()throws Exception{
        if(jsonMode)return Config.parse(raw.getText().toString());
        JSONObject j=new JSONObject(draft.pretty()),b=new JSONObject(),s=new JSONObject();
        j.put("language",String.valueOf(language.getSelectedItem()));
        for(Map.Entry<String,EditText> e:numbers.entrySet())j.put(e.getKey(),Double.parseDouble(e.getValue().getText().toString().trim().replace(',', '.')));
        for(Map.Entry<String,CheckBox> e:checks.entrySet())j.put(e.getKey(),e.getValue().isChecked());
        for(Map.Entry<String,Spinner> e:base.entrySet())b.put(e.getKey(),String.valueOf(e.getValue().getSelectedItem()));
        for(Map.Entry<String,Spinner> e:shift.entrySet()){
            String value=String.valueOf(e.getValue().getSelectedItem());if(!value.equals("INHERIT"))s.put(e.getKey(),value);
        }
        JSONObject radial=new JSONObject();
        for(int g=0;g<Radial.GROUPS.length;g++){JSONArray sectors=new JSONArray();for(int i=0;i<8;i++)sectors.put(new JSONObject()
            .put("key",String.valueOf(radialKeys[g][i].getSelectedItem()))
            .put("label",radialLabels[g][i].getText().toString()));
            radial.put(Radial.GROUPS[g],sectors);}
        for(int g=0;g<Radial.GROUPS.length;g++)j.put(Config.CHORD_KEYS[g],String.valueOf(chordSelectors[g].getSelectedItem()));
        j.put("bindings",b).put("shiftedBindings",s).put("radial",radial);
        return Config.parse(j.toString());
    }
    private void render()throws Exception{
        root.removeAllViews();
        if(jsonMode){
            raw=new EditText(a);raw.setTypeface(Typeface.MONOSPACE);raw.setTextSize(13);
            raw.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_MULTI_LINE|InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
            raw.setGravity(android.view.Gravity.TOP);raw.setText(draft.pretty());raw.setPadding(dp(12),dp(8),dp(12),dp(8));
            root.addView(raw,new FrameLayout.LayoutParams(-1,-1));
        }else root.addView(form(),new FrameLayout.LayoutParams(-1,-1));
        if(dialog!=null)dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setText(jsonMode?tr("Form","Форма"):"JSON");
    }
    AlertDialog show()throws Exception{
        root=new FrameLayout(a);
        // Keep the content scrollable in landscape rather than growing outside the screen.
        int h=Math.max(dp(120),Math.round(a.getResources().getDisplayMetrics().heightPixels*.60f));
        LinearLayout outer=vertical();outer.addView(root,new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,h));
        render();
        dialog=new AlertDialog.Builder(a).setTitle(tr("ONI: gamepad profile","ONI: профиль геймпада"))
            .setView(outer).setPositiveButton(tr("Save","Сохранить"),null)
            .setNeutralButton("JSON",null).setNegativeButton(tr("Cancel","Отмена"),null).create();
        dialog.setOnDismissListener(d->dismissed.run());dialog.show();
        dialog.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN|WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener(v->{
            try{draft=collect();jsonMode=!jsonMode;render();}catch(Exception e){error(e);}
        });
        dialog.setOnKeyListener((d,code,event)->{
            if(!ControllerTest.isPad(event.getSource()))return false;
            if(event.getAction()!=android.view.KeyEvent.ACTION_DOWN)return false;
            if(event.getRepeatCount()!=0)return false;
            switch(code){
                case android.view.KeyEvent.KEYCODE_BUTTON_L1:
                case android.view.KeyEvent.KEYCODE_BUTTON_R1:
                    if(!jsonMode&&refreshTabs!=null){selectedTab=(selectedTab+(code==android.view.KeyEvent.KEYCODE_BUTTON_L1?4:1))%5;refreshTabs.run();}return true;
                case android.view.KeyEvent.KEYCODE_BUTTON_B:dialog.cancel();return true;
                case android.view.KeyEvent.KEYCODE_BUTTON_X:dialog.getButton(AlertDialog.BUTTON_POSITIVE).performClick();return true;
                case android.view.KeyEvent.KEYCODE_BUTTON_A:
                    View focused=dialog.getCurrentFocus();if(focused!=null&&focused.isClickable())focused.performClick();return true;
                case android.view.KeyEvent.KEYCODE_BUTTON_Y:new ControllerTest(a,ru).show();return true;
                default:return false;
            }
        });
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{
            try{save.accept(collect());dialog.dismiss();Toast.makeText(a,tr("Profile saved","Профиль сохранён"),Toast.LENGTH_SHORT).show();}
            catch(Exception e){error(e);}
        });
        return dialog;
    }
    private void error(Exception e){Toast.makeText(a,e.getMessage()==null?e.toString():e.getMessage(),Toast.LENGTH_LONG).show();}
}
