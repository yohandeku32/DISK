package id.deku.disk;


import java.util.regex.Pattern;

final class DiscText {
    private static final Pattern CREDIT=Pattern.compile(
        "(?i)\\s*(?:[,;、，|&]|\\s+/\\s+|\\s+(?:x|×|and|dan|with|duet)\\s+|[\\[(]?\\b(?:feat(?:uring)?|ft)\\.?\\s+)");
    static String first(String artist){
        String name=CREDIT.split(artist,2)[0].trim();
        return name.isEmpty()?artist:name;
    }
}
