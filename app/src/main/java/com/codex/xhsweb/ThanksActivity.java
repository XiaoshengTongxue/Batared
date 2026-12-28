package com.codex.xhsweb;

import android.app.Activity;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.os.Build;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.ProgressBar;
import android.widget.TextView;

import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** A native, recycled list of the public supporters supplied by the project's remote JSON. */
public final class ThanksActivity extends Activity {
 private int page,ink,muted,card,divider,accent;
 private boolean dark,loading,failed,destroyed;
 private TextView status,empty,refresh;
 private EditText search;
 private ListView list;
 private ProgressBar progress;
 private final ArrayList<String> displayed=new ArrayList<>();
 private CommunityInfo metadata;
 private NameAdapter adapter;
 private final SharedPreferences.OnSharedPreferenceChangeListener listener=(prefs,key)->{
  if(key==null||CommunityInfo.SNAPSHOT.equals(key))runOnUiThread(()->{if(!destroyed){metadata=CommunityInfo.load(this);render();}});
 };

 @Override protected void onCreate(Bundle state){
  super.onCreate(state);
  dark=AppSettings.isNightMode(this);
  page=dark?0xff0a0a0a:Color.WHITE;ink=dark?0xfff2f2f2:0xff232323;
  muted=dark?0xffb1b1b1:0xff747478;card=dark?0xff1a1a1a:0xfff7f7f7;
  divider=dark?0xff2c2c2c:0xffe8e8e8;
  int primary=ThemeColor.getPrimary(this);accent=dark?ThemeColor.primaryForDark(primary):primary;
  metadata=CommunityInfo.load(this);configureWindow();setContentView(build());EyeCareOverlay.attach(this);
  refreshRemote();
 }
 @Override protected void onResume(){super.onResume();configureWindow();CommunityInfo.prefs(this).registerOnSharedPreferenceChangeListener(listener);metadata=CommunityInfo.load(this);render();}
 @Override protected void onPause(){CommunityInfo.prefs(this).unregisterOnSharedPreferenceChangeListener(listener);super.onPause();}
 @Override protected void onDestroy(){destroyed=true;super.onDestroy();}
 @Override public void onWindowFocusChanged(boolean focused){super.onWindowFocusChanged(focused);if(focused)configureWindow();}
 private void configureWindow(){
  getWindow().setStatusBarColor(page);getWindow().setNavigationBarColor(page);
  int flags=dark?0:View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR|(Build.VERSION.SDK_INT>=26?View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR:0);
  ReadingSystemBars.apply(getWindow(),AppSettings.fullscreenReading(this),flags);
 }
 private int dp(float x){return Math.round(getResources().getDisplayMetrics().density*x);}
 private GradientDrawable round(int color,int radius){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(radius));return d;}
 private RippleDrawable ripple(){return new RippleDrawable(ColorStateList.valueOf(0x22888888),null,round(Color.WHITE,12));}
 private TextView label(String s,int size,int color,boolean bold){
  TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);if(bold)t.setTypeface(null,Typeface.BOLD);return t;
 }
 private LinearLayout column(){LinearLayout view=new LinearLayout(this);view.setOrientation(LinearLayout.VERTICAL);return view;}
 private View build(){
  LinearLayout root=column();root.setBackgroundColor(page);
  LinearLayout header=new LinearLayout(this);header.setGravity(Gravity.CENTER_VERTICAL);header.setPadding(dp(8),0,dp(16),0);
  ImageView back=new ImageView(this);back.setImageResource(R.drawable.ic_back_round);back.setColorFilter(ink);back.setPadding(dp(11),dp(11),dp(11),dp(11));
  back.setContentDescription("返回");back.setBackground(ripple());back.setOnClickListener(v->{Haptics.play(this,Haptics.TAP);finish();});
  header.addView(back,new LinearLayout.LayoutParams(dp(44),dp(44)));
  TextView title=label("项目鸣谢",20,ink,true);header.addView(title,new LinearLayout.LayoutParams(0,-2,1));
  refresh=label("刷新",14,accent,true);refresh.setGravity(Gravity.CENTER);refresh.setBackground(ripple());
  refresh.setOnClickListener(v->{Haptics.play(this,Haptics.TAP);refreshRemote();});
  header.addView(refresh,new LinearLayout.LayoutParams(dp(72),dp(44)));root.addView(header,new LinearLayout.LayoutParams(-1,dp(56)));

  LinearLayout intro=column();intro.setPadding(dp(20),dp(8),dp(20),dp(12));root.addView(intro,new LinearLayout.LayoutParams(-1,-2));
  TextView subtitle=label("感谢每一位陪伴 Batared 的朋友。",15,ink,true);intro.addView(subtitle);
  LinearLayout state=new LinearLayout(this);state.setGravity(Gravity.CENTER_VERTICAL);
  LinearLayout.LayoutParams stateParams=new LinearLayout.LayoutParams(-1,-2);stateParams.topMargin=dp(8);intro.addView(state,stateParams);
  progress=new ProgressBar(this);progress.setIndeterminateTintList(ColorStateList.valueOf(accent));
  LinearLayout.LayoutParams progressParams=new LinearLayout.LayoutParams(dp(16),dp(16));progressParams.rightMargin=dp(8);
  state.addView(progress,progressParams);status=label("",13,muted,false);state.addView(status,new LinearLayout.LayoutParams(0,-2,1));
  search=new EditText(this);search.setSingleLine(true);search.setTextSize(15);search.setTextColor(ink);search.setHintTextColor(muted);search.setHint("搜索名单");
  search.setPadding(dp(16),dp(8),dp(16),dp(8));search.setBackground(round(card,14));search.setSelectAllOnFocus(false);search.setMaxLines(1);
  LinearLayout.LayoutParams searchParams=new LinearLayout.LayoutParams(-1,dp(48));searchParams.setMargins(dp(20),0,dp(20),dp(10));root.addView(search,searchParams);
  search.addTextChangedListener(new TextWatcher(){
   public void beforeTextChanged(CharSequence s,int st,int count,int after){}
   public void onTextChanged(CharSequence s,int st,int before,int count){render();}
   public void afterTextChanged(Editable s){}
  });
  list=new ListView(this);list.setDivider(new android.graphics.drawable.ColorDrawable(divider));list.setDividerHeight(dp(1));list.setPadding(dp(20),0,dp(20),dp(18));list.setClipToPadding(false);
  list.setRecyclerListener(v->{});adapter=new NameAdapter();list.setAdapter(adapter);root.addView(list,new LinearLayout.LayoutParams(-1,0,1));
  empty=label("",15,muted,false);empty.setGravity(Gravity.CENTER);empty.setPadding(dp(26),dp(24),dp(26),dp(24));root.addView(empty,new LinearLayout.LayoutParams(-1,0,1));
  root.setFocusableInTouchMode(true);root.requestFocus();getWindow().setSoftInputMode(android.view.WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN);
  render();return root;
 }
 private void render(){
  if(adapter==null||metadata==null)return;
  String needle=search.getText().toString().trim().toLowerCase(Locale.ROOT);
  displayed.clear();for(String s:metadata.thanks)if(needle.isEmpty()||s.toLowerCase(Locale.ROOT).contains(needle))displayed.add(s);
  adapter.notifyDataSetChanged();
  progress.setVisibility(loading?View.VISIBLE:View.GONE);
  refresh.setEnabled(!loading);refresh.setAlpha(loading?.55f:1f);
  int n=metadata.thanks.size();String count=needle.isEmpty()?n+" 位朋友":displayed.size()+" / "+n+" 位朋友";
  if(loading)status.setText(n>0?"正在更新 · "+count:"正在获取感谢名单…");
  else if(failed)status.setText(metadata.hasThanks?"联网更新失败 · 已显示上次名单":"联网更新失败，请点击刷新重试");
  else status.setText(metadata.hasThanks?count:"暂未配置感谢名单");
  boolean hasRows=!displayed.isEmpty();
  list.setVisibility(hasRows?View.VISIBLE:View.GONE);empty.setVisibility(hasRows?View.GONE:View.VISIBLE);
  if(!hasRows){
   if(n>0&&!needle.isEmpty())empty.setText("没有找到匹配的名字");else if(loading)empty.setText("正在加载，请稍候");else if(failed)empty.setText(metadata.hasThanks?"上次名单为空 · 点击刷新重试":"暂时无法获取名单 · 请点击刷新");
   else empty.setText(metadata.hasThanks?"目前还没有收到名单内容":"暂未配置感谢名单");
  }
 }
 private void refreshRemote(){
  if(loading||destroyed)return;
  loading=true;failed=false;render();
  android.content.Context app=getApplicationContext();
  new Thread(()->{
   boolean success=false;HttpURLConnection c=null;
   try{
    c=(HttpURLConnection)new URL(UpdateConfig.CONFIG_URL).openConnection();
    c.setConnectTimeout(8000);c.setReadTimeout(8000);c.setUseCaches(false);c.setInstanceFollowRedirects(true);c.setRequestProperty("Accept","application/json");
    if(c.getResponseCode()==200){
     try(InputStreamReader reader=new InputStreamReader(c.getInputStream(),StandardCharsets.UTF_8)){
      CommunityInfo value=CommunityInfo.accept(app,CommunityInfo.read(reader));success=value!=null;
     }
    }
   }catch(Exception ignored){}finally{if(c!=null)c.disconnect();}
   final boolean ok=success;
   runOnUiThread(()->{if(destroyed||isFinishing())return;loading=false;failed=!ok;metadata=CommunityInfo.load(this);render();});
  },"ThanksRefresh").start();
 }
 private final class NameAdapter extends BaseAdapter{
  public int getCount(){return displayed.size();}public String getItem(int p){return displayed.get(p);}public long getItemId(int p){return p;}
  public View getView(int p,View convert,ViewGroup parent){
   TextView name;if(convert instanceof LinearLayout){name=(TextView)((LinearLayout)convert).getChildAt(1);}
   else{
    LinearLayout row=new LinearLayout(ThanksActivity.this);row.setGravity(Gravity.CENTER_VERTICAL);
    row.setPadding(dp(14),dp(10),dp(14),dp(10));row.setMinimumHeight(dp(58));
    TextView dot=label("♥",20,accent,true);dot.setGravity(Gravity.CENTER);dot.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);dot.setBackground(round(card,12));
    row.addView(dot,new LinearLayout.LayoutParams(dp(36),dp(36)));
    name=label("",16,ink,true);name.setMaxLines(3);
    LinearLayout.LayoutParams pName=new LinearLayout.LayoutParams(0,-2,1);pName.leftMargin=dp(12);row.addView(name,pName);convert=row;
   }
   name.setText(getItem(p));return convert;
  }
 }
}
