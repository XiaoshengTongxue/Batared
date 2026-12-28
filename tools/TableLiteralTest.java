import java.lang.reflect.Method;
/** Checks only the JVM literal size boundary using synthetic data, not application strings. */
public class TableLiteralTest {
    static class Isolated extends ClassLoader {
        Class<?> define(byte[] b){return defineClass(null,b,0,b.length);}
    }
    public static void main(String[] args) throws Exception{
        Method gen=Class.forName("SealStrings").getDeclaredMethod("tableClass",String.class);gen.setAccessible(true);
        for(String input:new String[]{"", "A".repeat(16000),"A".repeat(16001),"Z".repeat(70000),
                "界".repeat(83000),"x".repeat(15999)+"😀"+"界\0".repeat(23000)}){
            byte[] bytes=(byte[])gen.invoke(null,input);
            Method read=new Isolated().define(bytes).getDeclaredMethod("blob");read.setAccessible(true);
            if(!input.equals(read.invoke(null)))throw new AssertionError("JVM representation changed");
        }
        System.out.println("PASS 6 constant-table boundaries, identical strings");
    }
}
