package id.deku.disk;

import java.util.Locale;
import java.util.regex.Pattern;

final class DiscText {
    private static final Pattern CREDIT=Pattern.compile(
        "(?i)\\s*(?:[,;、，|&]|\\s+/\\s+|\\s+(?:x|×|and|dan|with|duet)\\s+|[\\[(]?\\b(?:feat(?:uring)?|ft)\\.?\\s+)");
    static String first(String artist){
        String name=CREDIT.split(artist,2)[0].trim();
        return name.isEmpty()?artist:name;
    }
    static String shortTitle(String title,boolean tight){
        StringBuilder initials=new StringBuilder();
        int count=0;
        for(String word:title.split("\\s+")){
            for(int i=0;i<word.length();){
                int ch=word.codePointAt(i);
                if(Character.isLetterOrDigit(ch)){
                    initials.appendCodePoint(ch);
                    count++;
                    break;
                }
                i+=Character.charCount(ch);
            }
        }
        return count>3||(tight&&count>1)?initials.toString().toUpperCase(Locale.ROOT):title;
    }
}
