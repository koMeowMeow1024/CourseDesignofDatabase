package com.scms.service;

import com.lowagie.text.Chunk;
import com.lowagie.text.Document;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.pdf.BaseFont;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import com.scms.common.BizException;
import com.scms.security.LoginUser;
import com.scms.security.SecurityUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;

/**
 * 把课表、单个班级花名册画成 PDF。中文使用本机黑体，并嵌入文件，换一台电脑打开也不会变成方框。
 * 节次时间和前端 ScheduleView 保持一致：每节 45 分钟，课间 10 分钟。
 */
@Service
public class PdfExportService {

    private static final String[] DAYS = {"周一", "周二", "周三", "周四", "周五", "周六", "周日"};
    private static final String[] SLOT_TIMES = {
            "",
            "08:20-09:05", "09:15-10:00",
            "10:20-11:05", "11:15-12:00",
            "14:30-15:15", "15:25-16:10", "16:20-17:05", "17:15-18:00",
            "19:00-19:45", "19:55-20:40", "20:50-21:35"
    };
    private static final Color[] DAY_COLORS = {
            new Color(232, 243, 255),
            new Color(234, 250, 241),
            new Color(255, 246, 229),
            new Color(243, 234, 255),
            new Color(232, 248, 250),
            new Color(255, 240, 240),
            new Color(240, 242, 245)
    };
    private static final Color HEADER_BG = new Color(245, 247, 250);
    private static final Color LINE = new Color(220, 223, 230);
    private static final String[] FONT_CANDIDATES = {
            "C:/Windows/Fonts/simhei.ttf",
            "C:/Windows/Fonts/msyh.ttc,0",
            "C:/Windows/Fonts/simsun.ttc,0"
    };

    private static final Logger log = LoggerFactory.getLogger(PdfExportService.class);

    private final ScheduleService scheduleService;
    private final RosterService rosterService;
    private final JdbcTemplate jdbcTemplate;

    public PdfExportService(ScheduleService scheduleService, RosterService rosterService, JdbcTemplate jdbcTemplate) {
        this.scheduleService = scheduleService;
        this.rosterService = rosterService;
        this.jdbcTemplate = jdbcTemplate;
    }

    public record ExportFile(byte[] bytes, String filename) {}

    public ExportFile schedulePdf(String semester) {
        List<Map<String, Object>> rows = scheduleService.mySchedule(semester);
        Owner owner = owner();
        String sem = blank(semester) ? "全部学期" : semester.trim();
        String filename = safeFile("课表-" + owner.name + "-" + sem);

        byte[] bytes = render(PageSize.A4.rotate(), (document, title, body, small) -> {
            document.add(titleLine("我的课表", title));
            document.add(metaLine(owner.name + "　" + owner.noLabel + " " + owner.no + "　学期 " + sem, body));
            document.add(metaLine("每节 45 分钟，课间休息 10 分钟", small));
            document.add(new Paragraph(" "));
            document.add(scheduleTable(rows, body, small));
            List<String> loose = unscheduled(rows);
            if (!loose.isEmpty()) {
                document.add(new Paragraph(" "));
                document.add(metaLine("未排进星期节次的课程：" + String.join("、", loose), small));
            }
        });
        return new ExportFile(bytes, filename);
    }

    public ExportFile classRosterPdf(String semester, Integer classId) {
        List<Map<String, Object>> rows = rosterService.classRoster(semester, classId);
        Owner owner = owner();
        String sem = blank(semester) ? "全部学期" : semester.trim();
        String className = text(rows.get(0).get("className"));
        if (className.isEmpty()) className = "未命名班级";
        String filename = safeFile("花名册-" + className + "-" + sem);

        List<StudentLine> students = groupStudents(rows);
        String major = joinDistinct(rows, "majorName");
        String dept = joinDistinct(rows, "deptName");
        String klass = className;

        byte[] bytes = render(PageSize.A4, (document, title, body, small) -> {
            document.add(titleLine(klass + " 花名册", title));
            document.add(metaLine("学期 " + sem + "　任课教师 " + owner.name + "（" + owner.noLabel + " " + owner.no + "）", body));
            document.add(metaLine("学院 " + orDash(dept) + "　专业 " + orDash(major) + "　共 " + students.size() + " 人", body));
            document.add(metaLine("只包含本学期修读你所授课程的学生。", small));
            document.add(new Paragraph(" "));
            document.add(rosterTable(students, body));
        });
        return new ExportFile(bytes, filename);
    }

    public ExportFile courseRosterPdf(String semester, Integer courseId) {
        List<Map<String, Object>> rows = rosterService.courseRoster(semester, courseId);
        Owner owner = owner();
        String sem = blank(semester) ? "全部学期" : semester.trim();
        String courseName = text(rows.get(0).get("courseName"));
        if (courseName.isEmpty()) courseName = "未命名课程";
        String courseCode = text(rows.get(0).get("courseCode"));
        final String titleName = courseName;
        String filename = safeFile("花名册-" + courseName + "-" + sem);

        byte[] bytes = render(PageSize.A4, (document, title, body, small) -> {
            document.add(titleLine(titleName + " 花名册", title));
            document.add(metaLine("课程代码 " + orDash(courseCode) + "　学期 " + sem
                    + "　任课教师 " + owner.name + "（" + owner.noLabel + " " + owner.no + "）", body));
            document.add(metaLine("共 " + rows.size() + " 人", body));
            document.add(new Paragraph(" "));
            document.add(courseRosterTable(rows, body));
        });
        return new ExportFile(bytes, filename);
    }

    private PdfPTable courseRosterTable(List<Map<String, Object>> rows, Font body) {
        PdfPTable table = new PdfPTable(new float[]{0.7f, 1.5f, 1.1f, 1.6f, 2.0f, 2.2f});
        table.setWidthPercentage(100);
        table.setHeaderRows(1);
        for (String h : new String[]{"序号", "学号", "姓名", "班级", "专业", "学院"}) {
            table.addCell(headerCell(h, body));
        }
        java.util.Set<Integer> seen = new LinkedHashSet<>();
        int i = 1;
        for (Map<String, Object> row : rows) {
            if (!seen.add(num(row.get("studentId")))) continue;
            table.addCell(textCell(String.valueOf(i++), body, Element.ALIGN_CENTER));
            table.addCell(textCell(text(row.get("studentNo")), body, Element.ALIGN_CENTER));
            table.addCell(textCell(text(row.get("name")), body, Element.ALIGN_CENTER));
            table.addCell(textCell(orDash(text(row.get("className"))), body, Element.ALIGN_LEFT));
            table.addCell(textCell(orDash(text(row.get("majorName"))), body, Element.ALIGN_LEFT));
            table.addCell(textCell(orDash(text(row.get("deptName"))), body, Element.ALIGN_LEFT));
        }
        return table;
    }

    private PdfPTable scheduleTable(List<Map<String, Object>> rows, Font body, Font small) throws Exception {
        int maxSlot = 11;
        List<Placed> placed = new ArrayList<>();
        for (Map<String, Object> row : rows) {
            int day = num(row.get("weekday"));
            int start = num(row.get("startSlot"));
            int end = num(row.get("endSlot"));
            if (day < 1 || day > 7 || start < 1) continue;
            if (end < start) end = start;
            maxSlot = Math.max(maxSlot, Math.min(end, 14));
            place(placed, day - 1, start, end, courseBlock(row));
        }

        PdfPTable table = new PdfPTable(new float[]{1.35f, 1.7f, 1.7f, 1.7f, 1.7f, 1.7f, 1.7f, 1.7f});
        table.setWidthPercentage(100);
        table.setHeaderRows(1);
        table.addCell(headerCell("节次", body));
        for (String day : DAYS) table.addCell(headerCell(day, body));

        for (int slot = 1; slot <= maxSlot; slot++) {
            table.addCell(slotCell(slot, body, small));
            for (int day = 0; day < 7; day++) {
                Placed startHere = null;
                boolean covered = false;
                for (Placed p : placed) {
                    if (p.day != day) continue;
                    if (p.start == slot) startHere = p;
                    else if (slot > p.start && slot < p.start + p.span) covered = true;
                }
                if (startHere != null) {
                    PdfPCell cell = textCell(startHere.text.toString(), small, Element.ALIGN_LEFT);
                    cell.setRowspan(startHere.span);
                    cell.setBackgroundColor(DAY_COLORS[day % DAY_COLORS.length]);
                    cell.setMinimumHeight(28f * startHere.span);
                    table.addCell(cell);
                } else if (!covered) {
                    PdfPCell empty = textCell("", small, Element.ALIGN_CENTER);
                    empty.setMinimumHeight(28f);
                    table.addCell(empty);
                }
            }
        }
        return table;
    }

    private PdfPTable rosterTable(List<StudentLine> students, Font body) {
        PdfPTable table = new PdfPTable(new float[]{0.8f, 1.8f, 1.2f, 3.2f});
        table.setWidthPercentage(100);
        table.setHeaderRows(1);
        for (String h : new String[]{"序号", "学号", "姓名", "修读课程"}) {
            table.addCell(headerCell(h, body));
        }
        int i = 1;
        for (StudentLine s : students) {
            table.addCell(textCell(String.valueOf(i++), body, Element.ALIGN_CENTER));
            table.addCell(textCell(s.studentNo, body, Element.ALIGN_CENTER));
            table.addCell(textCell(s.name, body, Element.ALIGN_CENTER));
            table.addCell(textCell(String.join("、", s.courses), body, Element.ALIGN_LEFT));
        }
        return table;
    }

    private void place(List<Placed> placed, int day, int start, int end, String block) {
        int span = Math.max(1, end - start + 1);
        for (Placed p : placed) {
            if (p.day != day) continue;
            boolean overlap = start < p.start + p.span && start + span > p.start;
            if (!overlap) continue;
            if (p.text.length() > 0) p.text.append('\n');
            p.text.append(block);
            int newStart = Math.min(p.start, start);
            int newEnd = Math.max(p.start + p.span - 1, end);
            p.start = newStart;
            p.span = newEnd - newStart + 1;
            return;
        }
        Placed created = new Placed(day, start, span);
        created.text.append(block);
        placed.add(created);
    }

    private String courseBlock(Map<String, Object> row) {
        int start = num(row.get("startSlot"));
        int end = num(row.get("endSlot"));
        if (end < start) end = start;
        String time = periodTime(start, end);
        return text(row.get("courseName")) + "\n"
                + orDash(text(row.get("teacherName"))) + " · " + creditText(row.get("credit")) + " 学分\n"
                + slotLabel(start, end) + (time.isEmpty() ? "" : "  " + time);
    }

    private List<String> unscheduled(List<Map<String, Object>> rows) {
        List<String> names = new ArrayList<>();
        for (Map<String, Object> row : rows) {
            int day = num(row.get("weekday"));
            int start = num(row.get("startSlot"));
            if (day < 1 || day > 7 || start < 1) names.add(orDash(text(row.get("courseName"))));
        }
        return names;
    }

    private List<StudentLine> groupStudents(List<Map<String, Object>> rows) {
        Map<Integer, StudentLine> map = new LinkedHashMap<>();
        for (Map<String, Object> row : rows) {
            int id = num(row.get("studentId"));
            StudentLine line = map.get(id);
            if (line == null) {
                line = new StudentLine(text(row.get("studentNo")), text(row.get("name")));
                map.put(id, line);
            }
            String course = text(row.get("courseName"));
            if (!course.isEmpty()) line.courses.add(course);
        }
        return new ArrayList<>(map.values());
    }

    private Owner owner() {
        LoginUser user = SecurityUtils.getCurrentUser();
        if (SecurityUtils.isStudent() && user.getRefId() != null) {
            List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                    "SELECT name, student_no AS bizNo FROM student WHERE student_id = ?", user.getRefId());
            if (!rows.isEmpty()) {
                return new Owner(text(rows.get(0).get("name")), "学号", text(rows.get(0).get("bizNo")));
            }
        }
        if (SecurityUtils.isTeacher() && user.getRefId() != null) {
            List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                    "SELECT name, teacher_no AS bizNo FROM teacher WHERE teacher_id = ?", user.getRefId());
            if (!rows.isEmpty()) {
                return new Owner(text(rows.get(0).get("name")), "工号", text(rows.get(0).get("bizNo")));
            }
        }
        return new Owner(orDash(user.getName()), "账号", orDash(user.getUsername()));
    }

    private byte[] render(com.lowagie.text.Rectangle page, Painter painter) {
        BaseFont base = chineseFont();
        Font title = new Font(base, 16, Font.BOLD);
        Font body = new Font(base, 10, Font.NORMAL);
        Font small = new Font(base, 8, Font.NORMAL);
        Document document = new Document(page, 28, 28, 28, 28);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try {
            PdfWriter.getInstance(document, out);
            document.open();
            painter.paint(document, title, body, small);
            document.close();
            return out.toByteArray();
        } catch (BizException e) {
            throw e;
        } catch (Exception e) {
            log.error("导出 PDF 失败", e);
            throw BizException.of(500, "导出失败，请稍后再试");
        } finally {
            if (document.isOpen()) document.close();
        }
    }

    private BaseFont chineseFont() {
        for (String candidate : FONT_CANDIDATES) {
            String file = candidate.contains(",") ? candidate.substring(0, candidate.indexOf(',')) : candidate;
            if (!new File(file).isFile()) continue;
            try {
                return BaseFont.createFont(candidate, BaseFont.IDENTITY_H, BaseFont.EMBEDDED);
            } catch (Exception ignored) {
                // 换下一个本机字体
            }
        }
        throw BizException.of(500, "导出失败：这台电脑没有可用的中文字体");
    }

    private PdfPCell headerCell(String text, Font font) {
        PdfPCell cell = textCell(text, font, Element.ALIGN_CENTER);
        cell.setBackgroundColor(HEADER_BG);
        return cell;
    }

    private PdfPCell slotCell(int slot, Font body, Font small) {
        String time = slot >= 1 && slot < SLOT_TIMES.length ? SLOT_TIMES[slot] : "";
        Paragraph p = new Paragraph();
        p.setAlignment(Element.ALIGN_CENTER);
        p.setLeading(12f);
        p.add(new Chunk("第" + slot + "节", body));
        if (!time.isEmpty()) {
            p.add(Chunk.NEWLINE);
            p.add(new Chunk(time, small));
        }
        PdfPCell cell = new PdfPCell(p);
        dress(cell);
        cell.setHorizontalAlignment(Element.ALIGN_CENTER);
        cell.setMinimumHeight(28f);
        return cell;
    }

    private PdfPCell textCell(String value, Font font, int align) {
        Paragraph p = new Paragraph();
        p.setAlignment(align);
        p.setLeading(12f);
        String[] lines = value == null ? new String[]{""} : value.split("\n", -1);
        for (int i = 0; i < lines.length; i++) {
            if (i > 0) p.add(Chunk.NEWLINE);
            p.add(new Chunk(lines[i], font));
        }
        PdfPCell cell = new PdfPCell(p);
        dress(cell);
        cell.setHorizontalAlignment(align);
        return cell;
    }

    private void dress(PdfPCell cell) {
        cell.setVerticalAlignment(Element.ALIGN_MIDDLE);
        cell.setPadding(5f);
        cell.setBorderColor(LINE);
        cell.setUseAscender(true);
    }

    private Paragraph titleLine(String text, Font font) {
        Paragraph p = new Paragraph(text, font);
        p.setAlignment(Element.ALIGN_CENTER);
        p.setSpacingAfter(6f);
        return p;
    }

    private Paragraph metaLine(String text, Font font) {
        Paragraph p = new Paragraph(text, font);
        p.setAlignment(Element.ALIGN_CENTER);
        p.setSpacingAfter(2f);
        return p;
    }

    private static String periodTime(int start, int end) {
        if (start < 1 || start >= SLOT_TIMES.length) return "";
        String first = SLOT_TIMES[start].split("-")[0];
        int lastSlot = Math.min(end, SLOT_TIMES.length - 1);
        String last = SLOT_TIMES[lastSlot].contains("-") ? SLOT_TIMES[lastSlot].split("-")[1] : "";
        return last.isEmpty() ? "" : first + "-" + last;
    }

    private static String slotLabel(int start, int end) {
        return end != start ? "第" + start + "-" + end + "节" : "第" + start + "节";
    }

    private static String joinDistinct(List<Map<String, Object>> rows, String key) {
        LinkedHashSet<String> values = new LinkedHashSet<>();
        for (Map<String, Object> row : rows) {
            String v = text(row.get(key));
            if (!v.isEmpty()) values.add(v);
        }
        return String.join("、", values);
    }

    private static String creditText(Object value) {
        if (value instanceof BigDecimal bd) return bd.stripTrailingZeros().toPlainString();
        if (value == null) return "-";
        return value.toString();
    }

    private static int num(Object value) {
        if (value instanceof Number n) return n.intValue();
        if (value == null) return 0;
        try {
            return Integer.parseInt(value.toString());
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private static String text(Object value) {
        return value == null ? "" : String.valueOf(value).trim();
    }

    private static String orDash(String value) {
        return value == null || value.isBlank() ? "-" : value;
    }

    private static boolean blank(String value) {
        return value == null || value.isBlank();
    }

    static String safeFile(String name) {
        String cleaned = name.replaceAll("[\\\\/:*?\"<>|]", "").replaceAll("\\s+", " ").trim();
        if (cleaned.isEmpty()) cleaned = "导出";
        if (!cleaned.endsWith(".pdf")) cleaned = cleaned + ".pdf";
        return cleaned;
    }

    @FunctionalInterface
    private interface Painter {
        void paint(Document document, Font title, Font body, Font small) throws Exception;
    }

    private static final class Placed {
        final int day;
        int start;
        int span;
        final StringBuilder text = new StringBuilder();

        Placed(int day, int start, int span) {
            this.day = day;
            this.start = start;
            this.span = span;
        }
    }

    private static final class StudentLine {
        final String studentNo;
        final String name;
        final LinkedHashSet<String> courses = new LinkedHashSet<>();

        StudentLine(String studentNo, String name) {
            this.studentNo = studentNo;
            this.name = name;
        }
    }

    private record Owner(String name, String noLabel, String no) {}
}
