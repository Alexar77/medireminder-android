package com.example.medireminder.export;

import com.example.medireminder.data.dao.PrescriptionDrugDao;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

public class ExportUtils {
    private static final SimpleDateFormat SDF = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
    public static String todayIso() {
        Calendar c = Calendar.getInstance();
        return String.format(Locale.US,"%04d-%02d-%02d", c.get(Calendar.YEAR), c.get(Calendar.MONTH)+1, c.get(Calendar.DAY_OF_MONTH));
    }
    public static String shiftDaysIso(int delta) {
        Calendar c = Calendar.getInstance(); c.add(Calendar.DAY_OF_MONTH, delta);
        return String.format(Locale.US,"%04d-%02d-%02d", c.get(Calendar.YEAR), c.get(Calendar.MONTH)+1, c.get(Calendar.DAY_OF_MONTH));
    }
    public static boolean isValidIsoDate(String s) {
        if (s == null) return false;
        try { SDF.setLenient(false); SDF.parse(s); return s.matches("\\d{4}-\\d{2}-\\d{2}"); }
        catch (ParseException e) { return false; }
    }
    public static String toText(List<PrescriptionDrugDao.PrescriptionWithTerm> list) {
        StringBuilder sb = new StringBuilder();
        sb.append("Active Prescriptions (").append(list == null ? 0 : list.size()).append(")\n\n");
        if (list != null) for (PrescriptionDrugDao.PrescriptionWithTerm p : list) {
            sb.append("uid: ").append(p.uid).append("\n");
            sb.append("shortName: ").append(n(p.shortName)).append("\n");
            sb.append("timeTerm: ").append(n(p.termLabel)).append("\n");
            sb.append("startDate: ").append(n(p.startDate)).append("\n");
            sb.append("endDate: ").append(n(p.endDate)).append("\n");
            sb.append("doctorName: ").append(n(p.doctorName)).append("\n");
            sb.append("doctorLocation: ").append(n(p.doctorLocation)).append("\n");
            sb.append("hasReceivedToday: ").append(p.hasReceivedToday).append("\n");
            sb.append("lastDateReceived: ").append(n(p.lastDateReceived)).append("\n");
            sb.append("----\n");
        }
        return sb.toString().replace("\n", System.getProperty("line.separator"));
    }
    public static String toHtml(List<PrescriptionDrugDao.PrescriptionWithTerm> list) {
        StringBuilder sb = new StringBuilder();
        sb.append("<html><head><meta charset='utf-8'><title>MediReminder Export</title></head><body>");
        sb.append("<h1>Active Prescriptions</h1><table border='1' cellpadding='6' cellspacing='0'>");
        sb.append("<tr><th>uid</th><th>shortName</th><th>timeTerm</th><th>startDate</th><th>endDate</th><th>doctorName</th><th>doctorLocation</th><th>hasReceivedToday</th><th>lastDateReceived</th></tr>");
        if (list != null) for (PrescriptionDrugDao.PrescriptionWithTerm p : list) {
            sb.append("<tr>");
            sb.append(td(p.uid+"")); sb.append(td(n(p.shortName))); sb.append(td(n(p.termLabel)));
            sb.append(td(n(p.startDate))); sb.append(td(n(p.endDate))); sb.append(td(n(p.doctorName)));
            sb.append(td(n(p.doctorLocation))); sb.append(td(String.valueOf(p.hasReceivedToday))); sb.append(td(n(p.lastDateReceived)));
            sb.append("</tr>");
        }
        sb.append("</table></body></html>");
        return sb.toString();
    }
    private static String td(String s) { return "<td>" + escape(s) + "</td>"; }
    private static String n(String s) { return s == null ? "" : s; }
    private static String escape(String s) { return s.replace("&","&amp;").replace("<","&lt;").replace(">","&gt;"); }
}
