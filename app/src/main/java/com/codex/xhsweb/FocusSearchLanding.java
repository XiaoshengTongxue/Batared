package com.codex.xhsweb;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Rect;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.WindowInsets;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.*;
import java.util.List;

/** Search-first workspace. The central home card is never transformed or
 * reparented into a keyboard-sized scrolling surface. Editing has its own
 * fixed native header, separate from the optional history body. */
final class FocusSearchLanding extends FrameLayout {
    final EditText query;
    final ShellHeader capsule;
    final NativeUi ui;
    final MainActivity host;
    private final ScrollView landing,editorHistory;
    private final LinearLayout editor,editorBody;
    private final LinearLayout recent,editingRecent;
    private final TextView clear,editingClear;
    private final Switch clean,immersive;
    private int safeLeft,safeTop,safeRight,safeBottom,imeBottom;
    private boolean editing,imeVisible,sawIme;
    private int editEpoch,compactHeight,compactWidth;
    private final Rect visibleFrame=new Rect();
    private final int[] screenXY=new int[2];
    private final Runnable fitHistory=this::fitEditorHistory;
    private final android.view.ViewTreeObserver.OnGlobalLayoutListener legacyIme=this::legacyImeLayout;

    FocusSearchLanding(MainActivity a, boolean dark, int brand) {
        super(a);host=a;ui=new NativeUi(a,dark,brand);
        setBackgroundColor(ui.paper);
        landing=new ScrollView(a);
        landing.setFillViewport(true);landing.setVerticalScrollBarEnabled(false);
        landing.setOverScrollMode(OVER_SCROLL_IF_CONTENT_SCROLLS);
        addView(landing,new FrameLayout.LayoutParams(-1,-1));

        FrameLayout surround=new FrameLayout(a){
            @Override protected void onMeasure(int ws,int hs){
                int w=Math.max(0,Math.min(ui.dp(396),MeasureSpec.getSize(ws)-ui.dp(36)));
                if(getChildCount()>0)getChildAt(0).getLayoutParams().width=w;
                super.onMeasure(ws,hs);
            }
        };
        surround.setFocusableInTouchMode(true);
        landing.addView(surround,-1,-2);
        LinearLayout column=ui.box(true);ui.pad(column,0,30,0,28);
        surround.addView(column,new FrameLayout.LayoutParams(ui.dp(344),-2,Gravity.CENTER));

        LinearLayout tag=ui.box(false);tag.setGravity(Gravity.CENTER_VERTICAL);ui.pad(tag,11,6,11,6);
        tag.setBackground(ui.round(ui.soft,18));
        View dot=new View(a);dot.setBackground(ui.round(ui.accent,4));tag.addView(dot,ui.dp(7),ui.dp(7));
        TextView tagText=ui.text("专注模式",12,ui.accent,true);ui.pad(tagText,7,0,0,0);tag.addView(tagText,-2,-2);
        column.addView(tag,-2,-2);

        TextView heading=ui.text("想找什么？",31,ui.ink,true);heading.setLetterSpacing(-.035f);
        append(column,heading,-1,-2,17);
        TextView subtitle=ui.text("不刷推荐，只找你想看的内容。",14,ui.muted,false);subtitle.setLineSpacing(ui.dp(2),1);
        append(column,subtitle,-1,-2,9);

        capsule=new ShellHeader(a,a::submitFocusSearch,()->{},()->{},()->{});
        capsule.colors(dark,brand);
        capsule.setGlass(true,AppSettings.getTopBarBlur(a),AppSettings.getTopBarTransparency(a));
        append(column,capsule,-1,ui.dp(56),23);
        capsule.focusLanding(a::leaveFocusMode,this::openEditor);

        TextView guidance=ui.text("点击放大镜搜索笔记或用户",12,ui.muted,false);
        ui.pad(guidance,4,0,4,0);append(column,guidance,-1,-2,9);

        LinearLayout recentHeader=ui.box(false);
        clear=historyHeader(recentHeader);
        append(column,recentHeader,-1,-2,20);
        recent=ui.box(true);recent.setBackground(outline(20));column.addView(recent,-1,-2);
        LinearLayout prefHeader=ui.box(false);
        TextView prefName=ui.text("阅读偏好",16,ui.ink,true);prefHeader.addView(prefName,ui.lp(0,-2,1));
        TextView local=ui.text("仅专注模式生效",12,ui.muted,false);prefHeader.addView(local,-2,-2);
        append(column,prefHeader,-1,-2,25);
        LinearLayout preferences=ui.box(true);preferences.setBackground(outline(20));
        append(column,preferences,-1,-2,12);
        clean=preference(preferences,R.drawable.focus_read,"纯净阅读","隐藏互动区，专心阅读正文",AppSettings.focusCleanReading(a));
        divider(preferences,57);
        immersive=preference(preferences,R.drawable.n_expand,"沉浸浏览","直接全屏查看图片和视频",AppSettings.focusImmersive(a));
        clean.setOnCheckedChangeListener((v,checked)->AppSettings.setFocusCleanReading(a,checked));
        immersive.setOnCheckedChangeListener((v,checked)->AppSettings.setFocusImmersive(a,checked));

        // Keep the keyboard editor independent of the centered landing. A
        // narrow viewport or tall keyboard can only shrink the history body,
        // not the search field, submit button or back icon.
        editor=ui.box(true);editor.setBackgroundColor(ui.paper);
        editor.setVisibility(GONE);
        addView(editor,new FrameLayout.LayoutParams(-1,-1));
        FrameLayout headerSlot=new FrameLayout(a){
            @Override protected void onMeasure(int ws,int hs){
                if(getChildCount()>0)getChildAt(0).getLayoutParams().width=
                    Math.min(ui.dp(608),Math.max(0,MeasureSpec.getSize(ws)));
                super.onMeasure(ws,hs);
            }
        };
        editor.addView(headerSlot,-1,ui.dp(68));
        LinearLayout row=ui.box(false);row.setGravity(Gravity.CENTER_VERTICAL);ui.pad(row,5,5,10,5);
        headerSlot.addView(row,new FrameLayout.LayoutParams(-1,-1,Gravity.TOP|Gravity.CENTER_HORIZONTAL));
        ImageView back=ui.icon(R.drawable.ic_back,ui.ink,13);
        back.setContentDescription("返回专注首页");ui.click(back,this::closeEditor);
        row.addView(back,ui.dp(46),ui.dp(54));

        GlassBar field=new GlassBar(a);field.setGravity(Gravity.CENTER_VERTICAL);
        field.setGlassDark(dark);field.setGlass(true,AppSettings.getTopBarBlur(a),AppSettings.getTopBarTransparency(a));
        field.setElevation(0f);field.setTranslationZ(0f);ui.pad(field,12,0,4,0);
        LinearLayout.LayoutParams fp=ui.lp(0,ui.dp(54),1);fp.leftMargin=ui.dp(3);
        row.addView(field,fp);
        query=new EditText(a);query.setSingleLine(true);query.setTextSize(15);
        query.setTextColor(ui.ink);query.setHintTextColor(ui.muted);query.setHint("搜索笔记或用户");
        query.setContentDescription("搜索笔记或用户");query.setBackground(null);query.setPadding(0,0,0,0);
        query.setSelectAllOnFocus(true);query.setSaveEnabled(false);
        query.setImeOptions(EditorInfo.IME_ACTION_SEARCH|EditorInfo.IME_FLAG_NO_EXTRACT_UI|EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING);
        field.addView(query,new LinearLayout.LayoutParams(0,-1,1));
        ImageView delete=ui.icon(R.drawable.shell_close,ui.muted,11);delete.setContentDescription("清空搜索");
        ui.click(delete,()->{query.setText("");query.requestFocus();});
        field.addView(delete,ui.dp(34),ui.dp(44));
        ImageView submit=ui.icon(R.drawable.shell_search,ui.accent,12);
        submit.setContentDescription("搜索");
        ui.click(submit,this::submitQuery);
        field.addView(submit,ui.dp(46),ui.dp(46));
        query.setOnEditorActionListener((v,id,key)->{
            if(key!=null){
                if(key.getKeyCode()!=KeyEvent.KEYCODE_ENTER&&key.getKeyCode()!=KeyEvent.KEYCODE_NUMPAD_ENTER)return false;
                if(key.getAction()==KeyEvent.ACTION_DOWN&&key.getRepeatCount()==0)submitQuery();
                return true;
            }
            if(id!=EditorInfo.IME_ACTION_SEARCH&&id!=EditorInfo.IME_ACTION_DONE)return false;
            submitQuery();return true;
        });

        editorHistory=new ScrollView(a);
        editorHistory.setVerticalScrollBarEnabled(false);
        editorHistory.setOverScrollMode(OVER_SCROLL_IF_CONTENT_SCROLLS);
        editor.addView(editorHistory,ui.lp(-1,0,1));
        FrameLayout historySlot=new FrameLayout(a){
            @Override protected void onMeasure(int ws,int hs){
                if(getChildCount()>0)getChildAt(0).getLayoutParams().width=Math.max(0,Math.min(ui.dp(580),MeasureSpec.getSize(ws)-ui.dp(36)));
                super.onMeasure(ws,hs);
            }
        };
        editorHistory.addView(historySlot,-1,-2);
        editorBody=ui.box(true);ui.pad(editorBody,0,7,0,19);
        historySlot.addView(editorBody,new FrameLayout.LayoutParams(-1,-2,Gravity.TOP|Gravity.CENTER_HORIZONTAL));
        LinearLayout historyHeader=ui.box(false);editingClear=historyHeader(historyHeader);editorBody.addView(historyHeader,-1,-2);
        editingRecent=ui.box(true);editingRecent.setBackground(outline(20));editorBody.addView(editingRecent,-1,-2);

        setFocusableInTouchMode(true);
        setOnApplyWindowInsetsListener((v,in)->{
            if(Build.VERSION.SDK_INT>=30){
                // Do NOT add IME to whole-page padding. Edge-to-edge adjustResize
                // may already reduce the real viewport; only the scrollable
                // history below the fixed editor is adjusted for actual overlap.
                android.graphics.Insets safe=in.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());
                safeLeft=safe.left;safeTop=safe.top;safeRight=safe.right;safeBottom=safe.bottom;
                imeBottom=in.getInsets(WindowInsets.Type.ime()).bottom;
                observeIme(in.isVisible(WindowInsets.Type.ime()));
            }else{
                safeLeft=in.getSystemWindowInsetLeft();safeTop=in.getSystemWindowInsetTop();safeRight=in.getSystemWindowInsetRight();
                int bottom=in.getSystemWindowInsetBottom(),stable=in.getStableInsetBottom();
                safeBottom=bottom>stable+ui.dp(72)?stable:bottom;
                imeBottom=bottom>stable+ui.dp(72)?bottom:0;
                if(Build.VERSION.SDK_INT>=28&&in.getDisplayCutout()!=null){
                    android.view.DisplayCutout c=in.getDisplayCutout();safeLeft=Math.max(safeLeft,c.getSafeInsetLeft());safeRight=Math.max(safeRight,c.getSafeInsetRight());
                    safeTop=Math.max(safeTop,c.getSafeInsetTop());safeBottom=Math.max(safeBottom,c.getSafeInsetBottom());
                }
                observeIme(imeBottom>safeBottom+ui.dp(72));
            }
            applySafePadding();scheduleFit();
            return in;
        });
        editorHistory.addOnLayoutChangeListener((v,l,t,rr,b,ol,ot,orr,ob)->scheduleFit());
        reloadHistory();
        surround.requestFocus();
    }
    private void applySafePadding(){
        setPaddingIfChanged(landing,safeLeft,safeTop,safeRight,safeBottom);
        // No bottom IME inset is allowed to reduce the height of this header.
        setPaddingIfChanged(editor,safeLeft,safeTop,safeRight,0);
    }
    private void setPaddingIfChanged(View view,int l,int t,int rr,int b){
        if(view.getPaddingLeft()!=l||view.getPaddingTop()!=t||view.getPaddingRight()!=rr||view.getPaddingBottom()!=b)view.setPadding(l,t,rr,b);
    }
    private void scheduleFit(){removeCallbacks(fitHistory);if(editing)post(fitHistory);}
    private void fitEditorHistory(){
        if(!editing||editorHistory.getHeight()<=0)return;
        editorHistory.getLocationOnScreen(screenXY);
        int bottom=screenXY[1]+editorHistory.getHeight();
        int obstruction=0;
        editorHistory.getWindowVisibleDisplayFrame(visibleFrame);
        if(visibleFrame.bottom>screenXY[1])obstruction=Math.max(0,bottom-visibleFrame.bottom);
        if(Build.VERSION.SDK_INT>=30){
            Rect bounds=host.getWindowManager().getCurrentWindowMetrics().getBounds();
            int covered=imeVisible?Math.max(imeBottom,safeBottom):safeBottom;
            // If adjustResize already brought the editor's real bottom above
            // the keyboard, this contribution is zero, not imeBottom again.
            obstruction=Math.max(obstruction,Math.max(0,bottom-(bounds.bottom-covered)));
        }else if(!imeVisible)obstruction=Math.max(obstruction,safeBottom);
        int pad=Math.min(editorHistory.getHeight(),Math.max(0,obstruction));
        setPaddingIfChanged(editorHistory,0,0,0,pad);
    }
    private void observeIme(boolean shown){
        imeVisible=shown;
        if(!editing)return;
        if(shown){sawIme=true;return;}
        if(sawIme){
            final int ticket=editEpoch;
            // Keyboard back/hide restores the same landing; do not collapse
            // during its opening animation before the IME was ever visible.
            postDelayed(()->{if(editing&&ticket==editEpoch&&sawIme&&!imeVisible)closeEditor();},100);
        }
    }
    private void legacyImeLayout(){
        if(Build.VERSION.SDK_INT>=30||!editing)return;
        getWindowVisibleDisplayFrame(visibleFrame);
        getLocationOnScreen(screenXY);
        int gap=Math.max(0,screenXY[1]+getHeight()-visibleFrame.bottom);
        boolean resized=compactWidth==getWidth()&&compactHeight-getHeight()>ui.dp(90);
        observeIme(imeBottom>safeBottom+ui.dp(72)||gap>ui.dp(100)||resized);
        scheduleFit();
    }
    @Override protected void onAttachedToWindow(){
        super.onAttachedToWindow();
        if(Build.VERSION.SDK_INT<30)getViewTreeObserver().addOnGlobalLayoutListener(legacyIme);
        requestApplyInsets();
    }
    @Override protected void onDetachedFromWindow(){
        if(Build.VERSION.SDK_INT<30&&getViewTreeObserver().isAlive())getViewTreeObserver().removeOnGlobalLayoutListener(legacyIme);
        removeCallbacks(fitHistory);editEpoch++;super.onDetachedFromWindow();
    }
    private InputMethodManager keyboard(){return (InputMethodManager)host.getSystemService(Context.INPUT_METHOD_SERVICE);}
    private void openEditor(){
        if(editing)return;
        compactWidth=getWidth();compactHeight=getHeight();
        editing=true;sawIme=false;editEpoch++;
        reloadHistory();
        landing.setVisibility(GONE);editor.setVisibility(VISIBLE);
        applySafePadding();requestApplyInsets();editorHistory.scrollTo(0,0);
        query.requestFocus();query.selectAll();
        final int ticket=editEpoch;
        query.post(()->{if(editing&&ticket==editEpoch&&query.isShown())keyboard().showSoftInput(query,InputMethodManager.SHOW_IMPLICIT);});
        scheduleFit();
    }
    private void submitQuery(){
        if(!editing)return;
        String term=query.getText().toString().trim();
        if(term.isEmpty()){query.requestFocus();return;}
        closeEditor();host.submitFocusSearch(term);
    }

    private GradientDrawable outline(int radius){GradientDrawable d=ui.round(ui.paper,radius);d.setStroke(ui.dp(1),ui.hair);return d;}
    private void append(LinearLayout parent,View v,int width,int height,int margin){
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(width,height);lp.topMargin=ui.dp(margin);parent.addView(v,lp);
    }
    private void divider(LinearLayout parent,int start){
        View rule=new View(host);rule.setBackgroundColor(ui.hair);
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,ui.dp(1));p.leftMargin=ui.dp(start);p.rightMargin=ui.dp(14);parent.addView(rule,p);
    }
    private TextView historyHeader(LinearLayout header){
        TextView recLabel=ui.text("最近搜索",16,ui.ink,true);
        header.addView(recLabel,ui.lp(0,-2,1));
        TextView action=ui.text("清空",13,ui.muted,false);action.setGravity(Gravity.CENTER);
        ui.pad(action,14,0,9,0);action.setMinHeight(ui.dp(44));action.setContentDescription("清空最近搜索");
        ui.click(action,()->{FocusHistory.clear(host);if(!editing)query.setText("");reloadHistory();});
        header.addView(action,-2,-2);return action;
    }
    void reloadHistory(){
        List<String> terms=FocusHistory.read(host);
        fillHistory(recent,clear,terms);
        fillHistory(editingRecent,editingClear,terms);
    }
    private void fillHistory(LinearLayout list,TextView clearAction,List<String> terms){
        list.removeAllViews();
        clearAction.setVisibility(terms.isEmpty()?View.INVISIBLE:View.VISIBLE);
        if(terms.isEmpty()){
            LinearLayout empty=ui.box(false);ui.pad(empty,14,15,14,15);
            ImageView symbol=ui.icon(R.drawable.focus_clock,ui.muted,8);symbol.setBackground(ui.round(ui.fog,13));
            empty.addView(symbol,ui.dp(36),ui.dp(36));
            TextView message=ui.text("搜索记录会出现在这里",13,ui.muted,false);ui.pad(message,12,0,0,0);empty.addView(message,ui.lp(0,-2,1));
            list.addView(empty,-1,-2);return;
        }
        for(int i=0;i<terms.size();i++){
            String term=terms.get(i);
            if(i>0)divider(list,48);
            LinearLayout row=ui.box(false);row.setMinimumHeight(ui.dp(47));ui.pad(row,12,7,8,7);
            ImageView symbol=ui.icon(R.drawable.focus_clock,ui.muted,7);row.addView(symbol,ui.dp(34),ui.dp(34));
            TextView t=ui.line(term,14,ui.ink,false);ui.pad(t,9,0,4,0);row.addView(t,ui.lp(0,-2,1));
            ImageView arrow=ui.icon(R.drawable.ic_chevron_right,ui.muted,10);row.addView(arrow,ui.dp(34),ui.dp(32));
            row.setContentDescription("再次搜索："+term);
            ui.click(row,()->{closeEditor();host.submitFocusSearch(term);});
            row.setOnLongClickListener(v->{FocusHistory.remove(host,term);reloadHistory();return true;});
            list.addView(row,-1,-2);
        }
    }
    private Switch preference(LinearLayout parent,int icon,String title,String sub,boolean enabled){
        LinearLayout row=ui.box(false);ui.pad(row,13,13,11,13);
        ImageView picture=ui.icon(icon,ui.accent,9);picture.setBackground(ui.round(ui.soft,13));
        row.addView(picture,ui.dp(39),ui.dp(39));
        LinearLayout text=ui.box(true);ui.pad(text,12,0,6,0);
        text.addView(ui.text(title,14,ui.ink,true),-1,-2);
        TextView caption=ui.text(sub,12,ui.muted,false);ui.pad(caption,0,5,0,0);text.addView(caption,-1,-2);
        row.addView(text,ui.lp(0,-2,1));
        Switch control=new Switch(host);control.setShowText(false);control.setChecked(enabled);control.setContentDescription(title);
        control.setMinimumWidth(ui.dp(42));control.setMinimumHeight(ui.dp(44));
        ColorStateList thumbs=new ColorStateList(new int[][]{new int[]{android.R.attr.state_checked},new int[]{}},new int[]{ui.accent,ui.dark?0xffa4a8b4:0xffa9acb4});
        ColorStateList track=new ColorStateList(new int[][]{new int[]{android.R.attr.state_checked},new int[]{}},new int[]{ThemeColor.withAlpha(ui.accent,96),ui.hair});
        control.setThumbTintList(thumbs);control.setTrackTintList(track);
        row.addView(control,-2,-2);ui.click(row,()->control.setChecked(!control.isChecked()));
        parent.addView(row,-1,-2);return control;
    }
    boolean closeEditor(){
        if(!editing)return false;
        editing=false;sawIme=false;editEpoch++;removeCallbacks(fitHistory);
        if(query.getWindowToken()!=null)keyboard().hideSoftInputFromWindow(query.getWindowToken(),0);
        query.clearFocus();editor.setVisibility(GONE);landing.setVisibility(VISIBLE);
        requestFocus();applySafePadding();requestApplyInsets();reloadHistory();
        return true;
    }
    void resetCompact(){
        closeEditor();reloadHistory();
        clean.setChecked(AppSettings.focusCleanReading(host));immersive.setChecked(AppSettings.focusImmersive(host));
    }
}
