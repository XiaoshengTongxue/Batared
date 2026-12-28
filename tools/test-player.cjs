// Node 20+ and jsdom 26. A note can arrive before its stream or as a feed modal.
const fs=require('node:fs'),path=require('node:path'),assert=require('node:assert/strict');
const {JSDOM}=require('jsdom');
const source=fs.readFileSync(process.env.BATARED_ADAPTER||path.join(__dirname,'official-data.source.js'),'utf8');
const origin='https://www.xiaohongshu.com',cdn='https://sns-video-bd.xhscdn.com/';
const clip=cdn+'test_258.mp4?token=a%2Fb&one=1',blob='blob:'+origin+'/media';
function fixture({feed=false,src=blob,layout='xgplayer'}={}){
  const html='<div id="noteContainer"><div class="comments-container"><video id="reply" src="'+cdn+'other.mp4"></video></div>'+
    '<div class="'+layout+'"><video muted id="target" src="'+src+'"></video></div></div>';
  const home='<section class="note-item"><a class="cover" href="/explore/target?xsec_token=test"><img src="'+cdn+'a.jpg"><i class="play-icon"></i></a></section>';
  const {window:w}=new JSDOM('<div id="app">'+(feed?home:html)+'</div>',{url:origin+(feed?'/explore':'/explore/target'),runScripts:'outside-only'});
  const d=w.document;
  w.HTMLElement.prototype.getClientRects=function(){return this.closest('[hidden]')?[]:[{}]};
  Object.defineProperty(w.HTMLMediaElement.prototype,'paused',{get(){return !this.playing}});
  w.HTMLMediaElement.prototype.pause=function(){this.playing=false};
  w.HTMLMediaElement.prototype.play=function(){this.playing=true;this.dispatchEvent(new w.Event('play'));return Promise.resolve()};
  let notify=null;
  w.PerformanceObserver=class {
    constructor(fn){this.fn=fn}
    observe(){notify=this.fn}
    disconnect(){if(notify===this.fn)notify=null}
  };
  const item={noteId:'target',type:'video',video:{}};
  w.__INITIAL_STATE__={note:{noteDetailMap:{target:{note:item}}}};
  w.eval(source);const api=w.__brData;
  if(feed){
    d.querySelector('a').onclick=e=>{
      e.preventDefault();w.history.pushState({},'',e.currentTarget.href);
      d.querySelector('#app').innerHTML=html;
    };
    const row=api.get('feed',true).rows[0];
    assert(row&&row.video);
    assert(api.act('read',JSON.stringify({id:row.id,key:row.key,grid:true})));
  }
  const note=()=>api.get('note',true).note;
  const stream=()=>Array.from(note().playback,x=>x.url);
  const resource=(url,time=w.performance.now(),initiatorType='xmlhttprequest')=>{
    notify?.({getEntries:()=>[{name:url,startTime:time,initiatorType}]});
  };
  const v=d.getElementById('target');
  return {w,d,api,note,item,v,stream,resource};
}
{
  const {w,api,v,d,note,stream,resource}=fixture({feed:true});
  assert.equal(typeof api.player,'undefined','no WebView player commands');
  assert.equal(note().video,'');
  assert.deepEqual(stream(),[]);
  d.getElementById('reply').remove();
  resource(cdn+'old.mp4',0);
  resource(cdn+'audio.mp4');
  resource(cdn+'part_a12.mp4');
  resource(cdn+'segment-9.mp4');
  resource(cdn+'poster.mp4',w.performance.now(),'img');
  resource('https://sns-video.xhscdn.com.badsite.invalid/file.mp4');
  resource(cdn+'part.m4s');
  assert.deepEqual(stream(),[],'no old feed, unrelated audio, fragments or offsite URLs');
  resource(clip);
  assert.deepEqual(Array.from(api.get('note',false).note.playback,x=>x.url),[clip],'late request wakes the reader');
  assert.equal(note().video,'','playback sources do not replace the download URL');
  assert.equal(v.src,blob);
  v.play();assert(v.paused,'hidden website cannot own playback');
  assert(!d.querySelector('[data-br-frame],[data-br-player]'));
  resource(cdn+'unrelated.mp4');
  assert.deepEqual(stream(),[],'ambiguous requests are ignored');
  api.official=true;v.play();assert(!v.paused,'opening the original explicitly still works');
  api.official=false;api.silence();assert(v.paused);w.close();
}
{
  const {w,d,api,stream,item}=fixture();
  assert.deepEqual(stream(),[]);
  api.mediaHint('target',clip);
  assert.deepEqual(stream(),[],'comment videos prevent guessing the source');
  d.getElementById('reply').remove();
  assert.deepEqual(stream(),[clip],'use a single current Range request before it completes');
  w.history.pushState({},'','/explore/next');api.mediaHint('target',clip);
  assert.deepEqual(stream(),[],'switching notes drops old media');
  w.close();
}
{
  const {w,d,stream,v,note,item}=fixture({src:clip});
  assert.deepEqual(stream(),[clip]);
  assert.equal(note().video,clip);
  v.src=blob;
  item.video={url:cdn+'fallback.mp4',media:{stream:{h264:[
    {masterUrl:clip,backupUrls:[cdn+'backup.mp4']},{masterUrl:clip},{masterUrl:'file:///bad.mp4'}],
    h265:[{master_url:cdn+'hevc.mp4'}],av1:[{masterUrl:cdn+'protected.mp4',drm:true}]}}};
  assert.deepEqual(stream(),[clip,cdn+'hevc.mp4',cdn+'fallback.mp4',cdn+'backup.mp4']);
  const mask=d.createElement('div');mask.className='login-mask';d.body.append(mask);assert.deepEqual(stream(),[]);
  mask.className='verify-container';assert.deepEqual(stream(),[]);mask.remove();
  item.noteId='different';assert.deepEqual(stream(),[]);item.noteId='target';
  Object.defineProperty(v,'mediaKeys',{value:{}});
  assert.deepEqual(stream(),[]);
  v.remove();assert.equal(stream()[0],clip,'metadata can arrive before the video element');
  w.close();
}
{
  const {w,d,api,v,note,stream,item}=fixture({src:clip});
  const alt=cdn+'portrait.mp4',mirror=cdn+'mirror.mp4';
  item.video={media:{stream:{h264:[{masterUrl:alt,width:1080,height:1920,hasWatermark:true,backupUrls:[mirror]},
    {masterUrl:cdn+'not-a-video.mp4',audioOnly:true}],h265:[{masterUrl:clip,qualityType:'HD_720P'}]}}};
  const rows=note().playback;
  assert.deepEqual(stream(),[clip,alt,mirror]);
  assert.equal(rows[0].origin,'page');assert.equal(rows[0].codec,'h265');assert.equal(rows[0].pixels,720);
  assert(rows[0].stream);assert.equal(rows[0].mark,0);assert.equal(rows[1].mark,1);
  assert.equal(rows[1].pixels,1080);assert.equal(rows[2].mark,1);assert.equal(rows[2].origin,'backup');
  assert.equal(rows[2].pixels,1080);assert.equal(note().video,clip);
  v.src=blob;d.getElementById('reply').remove();
  api.mediaHint('target',clip);
  assert.equal(note().playback.find(x=>x.url===clip).origin,'page','blob selects the matched rendition');
  item.video.media.stream.h265[0].drm=true;
  assert(!stream().includes(clip),'DRM variant cannot reappear via resource timing');
  w.close();
}
{
  const {w,d,api,v,note,stream,item}=fixture();
  d.getElementById('reply').remove();
  v.player={config:{definition:{list:[{url:clip,definition:'540p'}]}}};
  item.video={media:{stream:{h264:[{masterUrl:cdn+'known.mp4',width:3840,height:2160}]}}};
  api.mediaHint('target',cdn+'other.mp4');
  assert.deepEqual(stream(),[clip,cdn+'known.mp4'],'unrelated preload cannot override known sources');
  assert.equal(note().playback[0].pixels,540);assert.equal(note().playback[1].pixels,2160);
  assert.equal(note().video,'');w.close();
}
for(const layout of ['xgplayer','media-container','video-player-media','direct']){
  const {w,d,v,note,stream}=fixture({layout});
  assert.deepEqual(stream(),[]);
  v.player={config:{url:[{url:clip}]}};
  assert.equal(stream()[0],clip);delete v.player;
  const live={noteDetailMap:{target:{note:{noteId:'target',type:'video',video:{url:clip}}}}};
  d.getElementById('app').__vue_app__={config:{globalProperties:{$pinia:{state:{value:{note:live}}}}}};
  assert.deepEqual(stream(),[clip],'hydrated note in '+layout);
  assert.equal(note().video,'');
  w.close();
}
const java=n=>fs.readFileSync(path.join(__dirname,'../app/src/main/java/com/codex/xhsweb',n+'.java'),'utf8');
assert.doesNotMatch(java('NativeReader'),/WebView|useWeb|webPending|webLayer|command\("mount"|setMediaPlaybackRequiresUserGesture/);
assert.match(java('NativeReader'),/new NotePlayer\(/);
assert.match(java('NotePlayer'),/PlaybackPulse.Result.MEDIA_STALL/);
console.log('OK native-only note player, feed transitions, delayed streams, Range hints, source selection, guards and explicit original');
