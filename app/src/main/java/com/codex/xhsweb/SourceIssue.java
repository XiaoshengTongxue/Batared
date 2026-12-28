package com.codex.xhsweb;

/** Presentation for fixed, local diagnostic categories. Never display a URL, server text, or identity. */
final class SourceIssue {
    final String title,detail;
    private SourceIssue(String title,String detail){this.title=title;this.detail=detail;}
    static SourceIssue forReason(String value,int code){
        if("tls".equals(value))return new SourceIssue("安全连接失败","未加载证书异常的页面。请核对手机日期和时间，再重试。");
        if("network".equals(value))return new SourceIssue("未能连接官方页面","连接失败或请求超时。可以重试，或打开官方页面确认是否能访问。");
        if("http".equals(value)){
            if(code==401||code==403)return new SourceIssue("官方页面未允许访问","可打开官方页面确认是否需要登录或验证。不会自动切换或清除账号。");
            if(code==429)return new SourceIssue("官方页面请求过于频繁","稍后再试；当前页面不会自动反复请求。");
            if(code>=500&&code<=599)return new SourceIssue("官方服务暂时不可用","服务器返回 HTTP "+code+"，请稍后重试。");
            return new SourceIssue("官方页面未能打开",code>=400&&code<=599?"服务器返回 HTTP "+code+"。可查看官方页面。":"可查看官方页面，或稍后重试。");
        }
        if("compat".equals(value))return new SourceIssue("当前网页内核未能显示此页","可先查看官方页面；如有可用更新，请更新系统 WebView 或提供内核的浏览器后重试。");
        if("render".equals(value))return new SourceIssue("页面显示中断","可以重新加载；如仍无内容，请退出并重新打开应用。");
        return new SourceIssue("暂未读到页面内容","页面未返回可显示的内容。这不一定是网络问题，可重新加载或查看官方页面。");
    }
    private SourceIssue(){throw new AssertionError();}
}
