package it.vocaltext.app;
public class TestSmartText {public static void main(String[] args){
if(!SmartText.format("Ciao. Come va? Bene. Arrivo.",false).equals("Ciao. Come va? Bene.\n\nArrivo."))throw new AssertionError("paragraphs");
if(!SmartText.format("Ehm, ciao eh grazie",true).equals("ciao grazie"))throw new AssertionError("fillers");
String d=SmartText.details("Domani 15 dicembre alle 09:30, 333 123 4567, a@b.it");for(String x:new String[]{"Domani","15 dicembre","09:30","333 123 4567","a@b.it"})if(!d.contains(x))throw new AssertionError(x);
if(SmartText.expired(0,0,999999999)||!SmartText.expired(0,1,86400001)||SmartText.expired(0,1,86400000))throw new AssertionError("retention");
if(!SmartText.details("ciao").startsWith("Nessun"))throw new AssertionError("empty");
System.out.println("Passed 11 SmartText checks");}}