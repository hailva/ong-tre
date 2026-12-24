package com.example.ongtre;

import java.util.regex.Pattern;
import java.util.regex.Matcher;
import java.text.Normalizer;
import java.util.Arrays;
import java.util.List;

final class SpokenMoney {
    private static final List<String> DIGITS=Arrays.asList("khong","mot","hai","ba","bon","nam","sau","bay","tam","chin");
    private static final Pattern WORDS=Pattern.compile(
            "\\b((?:(?:khong|mot|hai|ba|bon|tu|nam|lam|sau|bay|tam|chin|muoi|tram|linh|le)\\s+){1,8})(nghin|ngan|trieu|dong)\\b");

    static String convert(String raw) {
        String line=Normalizer.normalize(raw,Normalizer.Form.NFC);
        Matcher m=WORDS.matcher(Interpreter.normalize(line));
        StringBuilder out=new StringBuilder();
        int start=0;
        while(m.find()) {
            int sum=0,last=0;
            for(String w:m.group(1).trim().split("\\s+")) {
                if(w.equals("tram")) { sum+=Math.max(1,last)*100; last=0; }
                else if(w.equals("muoi")) { sum+=Math.max(1,last)*10; last=0; }
                else if(w.equals("linh") || w.equals("le")) last=0;
                else last=w.equals("lam")?5:w.equals("tu")?4:DIGITS.indexOf(w);
            }
            out.append(line,start,m.start()).append(sum+last).append(' ').append(line,m.start(2),m.end());
            start=m.end();
        }
        return out.append(line.substring(start)).toString();
    }
}
