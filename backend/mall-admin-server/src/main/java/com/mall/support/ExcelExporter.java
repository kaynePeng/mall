package com.mall.support;

import org.apache.poi.ss.usermodel.BorderStyle;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.HorizontalAlignment;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.VerticalAlignment;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * 通用 .xlsx 导出工具：调用方只声明「列定义（表头 + 取值函数）+ 数据」，不用碰 POI。
 * 单元格值支持 String / Number / BigDecimal（两位小数）/ LocalDateTime / null。
 * shortcut: 一次性在内存里生成，行数由调用方限制（见 MAX_ROWS）；要几十万行时改成 SXSSF 流式写。
 */
public final class ExcelExporter {

    /** 单次导出上限，避免后台一键把整库拉进内存 */
    public static final int MAX_ROWS = 5000;

    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private ExcelExporter() {
    }

    public static <T> byte[] export(String sheetName, List<ExcelColumn<T>> columns, List<T> rows) {
        try (Workbook workbook = new XSSFWorkbook()) {
            Sheet sheet = workbook.createSheet(sheetName);
            CellStyle headStyle = headerStyle(workbook);
            CellStyle moneyStyle = moneyStyle(workbook);

            Row head = sheet.createRow(0);
            for (int i = 0; i < columns.size(); i++) {
                Cell cell = head.createCell(i);
                cell.setCellValue(columns.get(i).label());
                cell.setCellStyle(headStyle);
            }
            sheet.createFreezePane(0, 1);

            int rowIndex = 1;
            for (T item : rows) {
                Row row = sheet.createRow(rowIndex++);
                for (int i = 0; i < columns.size(); i++) {
                    writeCell(row.createCell(i), columns.get(i).value().apply(item), moneyStyle);
                }
            }

            for (int i = 0; i < columns.size(); i++) {
                // 中文 autoSize 偏窄，留点余量并封顶，避免地址列拉成几千像素
                sheet.autoSizeColumn(i);
                sheet.setColumnWidth(i, Math.min(sheet.getColumnWidth(i) + 512, 60 * 256));
            }
            return toBytes(workbook);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static void writeCell(Cell cell, Object value, CellStyle moneyStyle) {
        switch (value) {
            case BigDecimal amount -> {
                cell.setCellValue(amount.doubleValue());
                cell.setCellStyle(moneyStyle);
            }
            case Number number -> cell.setCellValue(number.doubleValue());
            case LocalDateTime time -> cell.setCellValue(time.format(TIME_FORMAT));
            case null -> cell.setCellValue("");
            default -> cell.setCellValue(String.valueOf(value));
        }
    }

    private static byte[] toBytes(Workbook workbook) throws IOException {
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            workbook.write(out);
            return out.toByteArray();
        }
    }

    private static CellStyle headerStyle(Workbook workbook) {
        CellStyle style = workbook.createCellStyle();
        Font font = workbook.createFont();
        font.setBold(true);
        style.setFont(font);
        style.setFillForegroundColor(IndexedColors.GREY_25_PERCENT.getIndex());
        style.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        style.setAlignment(HorizontalAlignment.CENTER);
        style.setVerticalAlignment(VerticalAlignment.CENTER);
        style.setBorderBottom(BorderStyle.THIN);
        return style;
    }

    private static CellStyle moneyStyle(Workbook workbook) {
        CellStyle style = workbook.createCellStyle();
        style.setDataFormat(workbook.createDataFormat().getFormat("0.00"));
        return style;
    }
}