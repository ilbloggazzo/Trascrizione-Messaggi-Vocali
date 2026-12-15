package it.vocaltext.app;
import java.util.*;
import java.util.regex.*;
final class SmartText {
    static String format(String input, boolean fillers) {
        String s=input.trim().replaceAll("\\s+"," ");
        if(fillers) s=s.replaceAll("(?iu)(^|(?<=\\s))(?:(?:eh|ehm|mmm|umm)(?:[,;]?[ \\t]+|$))+(?=\\S|$)","").trim();
        s=s.replaceAll("\\s+([,;:!?])","$1").replaceAll(" {2,}"," ");
        if(s.isEmpty())return input;
        String[] parts=s.split("(?<=[.!?])\\s+(?=\\p{Lu})");
        StringBuilder out=new StringBuilder();
        for(int i=0;i<parts.length;i++){if(i>0)out.append(i%3==0?"\n\n":" ");out.append(parts[i]);}
        return out.toString();
    }
    private static void collect(StringBuilder out,String label,String input,String regex){
        Matcher m=Pattern.compile(regex,Pattern.CASE_INSENSITIVE|Pattern.UNICODE_CASE).matcher(input);Set<String> found=new LinkedHashSet<>();while(m.find()&&found.size()<20)found.add(m.group());
        if(!found.isEmpty()){if(out.length()>0)out.append("\n\n");out.append(label).append(":\n");for(String x:found)out.append("• ").append(x).append('\n');}
    }
    static String details(String text){StringBuilder out=new StringBuilder();
        collect(out,"Date e riferimenti temporali",text,"\\b(?:[0-3]?\\d[/.-][01]?\\d[/.-](?:\\d{4}|\\d{2})|[0-3]?\\d\\s+(?:gennaio|febbraio|marzo|aprile|maggio|giugno|luglio|agosto|settembre|ottobre|novembre|dicembre)(?:\\s+\\d{4})?|oggi|domani|dopodomani|lunedì|martedì|mercoledì|giovedì|venerdì|sabato|domenica)\\b");
        collect(out,"Orari possibili",text,"\\b(?:[01]?\\d|2[0-3])[:.][0-5]\\d\\b");
        collect(out,"Numeri di telefono possibili",text,"(?<![\\p{L}\\d])(?:\\+39[ ]?)?(?:3\\d{2}[ -]?\\d{3}[ -]?\\d{4}|0\\d{1,3}[ -]\\d{5,8})(?!\\d)");
        collect(out,"Email",text,"[A-Z0-9._%+-]+@[A-Z0-9.-]+\\.[A-Z]{2,}");
        return out.length()==0?"Nessun riferimento riconosciuto automaticamente.":out.toString().trim();
    }
    static boolean expired(long timestamp,int days,long now){return days>0&&timestamp<now-days*86400000L;}
}
