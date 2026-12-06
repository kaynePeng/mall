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

/**
 * 极简 .xlsx 写入器：一行表头 + 数据行，金额走数字格式、时间走字符串，够后台列表导出用。
 * shortcut: 一次性在内存里生成，行数受调用方 MAX_EXPORT 约束；需要几十万行时改 SXSSF 流式写。
 */
public final class ExcelExporter {

    /** 单次导出上限，避免后台一键把整库拉进内存 */
    public static final int MAX_ROWS = 5000;

    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final Workbook workbook = new XSSFWorkbook();
    private final Sheet sheet;
    private final CellStyle headStyle;
    private final CellStyle moneyStyle;
    private final int columnCount;
    private int rowIndex;

    public ExcelExporter(String sheetName, String... headers) {
        this.sheet = workbook.createSheet(sheetName);
        this.columnCount = headers.length;
        this.headStyle = headerStyle(workbook);
        this.moneyStyle = moneyStyle(workbook);
        Row row = sheet.createRow(rowIndex++);
        for (int i = 0; i < headers.length; i++) {
            Cell cell = row.createCell(i);
            cell.setCellValue(headers[i]);
            cell.setCellStyle(headStyle);
        }
        sheet.createFreezePane(0, 1);
    }

    /** 值支持 String / Number / BigDecimal（金额，两位小数）/ LocalDateTime / null */
    public ExcelExporter row(Object... values) {
        // 列数与表头不一致基本是改列时漏改了一边，早失败好过导出一张错位的表
        if (values.length != columnCount) {
            throw new IllegalArgumentException("导出列数与表头不一致：" + values.length + " != " + columnCount);
        }
        Row row = sheet.createRow(rowIndex++);
        for (int i = 0; i < columnCount; i++) {
            Object value = values[i];
            Cell cell = row.createCell(i);
            if (value instanceof BigDecimal amount) {
                cell.setCellValue(amount.doubleValue());
                cell.setCellStyle(moneyStyle);
            } else if (value instanceof Number number) {
                cell.setCellValue(number.doubleValue());
            } else if (value instanceof LocalDateTime time) {
                cell.setCellValue(time.format(TIME_FORMAT));
            } else {
                cell.setCellValue(value == null ? "" : String.valueOf(value));
            }
        }
        return this;
    }

    public byte[] bytes() {
        for (int i = 0; i < columnCount; i++) {
            sheet.autoSizeColumn(i);
            // 中文 autoSize 偏窄，留点余量并封顶，避免地址列拉成几千像素
            sheet.setColumnWidth(i, Math.min(sheet.getColumnWidth(i) + 512, 60 * 256));
        }
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            workbook.write(out);
            workbook.close();
            return out.toByteArray();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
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