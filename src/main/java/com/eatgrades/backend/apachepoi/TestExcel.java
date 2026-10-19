package com.eatgrades.backend.apachepoi;

import org.springframework.stereotype.Repository;

import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.DateUtil;

import java.util.Map;
import java.util.HashMap;
import java.util.List;
import java.util.ArrayList;

import java.io.File;
import java.io.FileInputStream;

// Marks this class as a Spring-managed repository component
@Repository
public class TestExcel {
    private String path = System.getProperty("user.dir");
    private String sheetPath = path.substring(0, path.length() - 7)
        .concat("/test-data/29508047 FOIA Fall 2025 Grade_Distribution_summary_by_term_course_and_final_grade .xlsx");
    
    private FileInputStream file;
    private Workbook workbook;
    private Map<Integer, List<String>> data;

    public TestExcel() {
        try {
            FileInputStream file = new FileInputStream(new File(sheetPath));
            Workbook workbook = new XSSFWorkbook(file);
        } catch(Exception e) {
            System.err.println("FAILED! Sheet file not found!");
            return;
        }
        Sheet sheet = workbook.getSheetAt(0);

        data = new HashMap<>();
        int i = 0;
        for (Row row : sheet) {
            data.put(i, new ArrayList<String>());
            for (Cell cell : row) {
                switch (cell.getCellType()) {
                    case STRING: 
                        data.get(new Integer(i)).add(cell.getRichStringCellValue().getString());
                        break;
                    case NUMERIC: 
                        if (DateUtil.isCellDateFormatted(cell)) {
                            data.get(i).add(cell.getDateCellValue() + "");
                        } else {
                            data.get(i).add(cell.getNumericCellValue() + "");
                        } 
                        break;
                    case BOOLEAN: 
                        data.get(i).add(cell.getBooleanCellValue() + "");
                        break;
                    case FORMULA: 
                        data.get(i).add(cell.getCellFormula() + "");
                        break;
                    default: data.get(new Integer(i)).add(" ");
                }
            }
            i++;
        }
    }

    public Map<Integer, List<String>> getAllData() {
        return data;
    }

    public String getCell(Integer i, Integer j) {
        return data.get(i).get(i);
    }
}