package com.codex.xhsweb;

final class SearchTerm299Test {
    static int tests;
    static void want(boolean expected,String requested,String raw,String decoded){
        tests++;
        if(SearchTerm.matches(requested,raw,decoded)!=expected)
            throw new AssertionError("query identity case "+tests);
    }
    public static void main(String[] args){
        want(true,"相机","相机","相机");
        want(true,"ＡＢＣ","abc","abc");
        want(true,"  重庆   工程学院 ","重庆 工程学院","重庆 工程学院");
        want(true,"编程\u3000练习","编程 练习","编程 练习");
        want(true,"travel\u00a0note","Travel note","Travel note");
        want(true,"猫🐱","猫🐱","猫🐱");
        want(true,"摄影","%E6%91%84%E5%BD%B1","摄影");
        want(true,"C++ 100%","C++ 100%","C++ 100%");
        want(false,"","",null);
        want(false,"相机","","");
        want(false,"ONE","TWO","TWO");
        want(false,"笔记 1","笔记 2","笔记 2");
        want(false,"C++","C#","C#");
        want(false,"猫🐱","猫🐶","猫🐶");
        want(false,"人工智能","人工 智能","人工 智能");
        want(false,"清华大学","清华","清华");
        want(false,"A","AB","AB");
        want(false,"keyword",null,null);
        want(false,"100%","100",null);
        System.out.println("OK "+tests+" search-term identity cases");
    }
}
