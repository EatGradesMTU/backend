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
    private String sheetPath = ("/data/29508047 FOIA Fall 2025 Grade_Distribution_summary_by_term_course_and_final_grade .xlsx");
    
    //private FileInputStream file;
    //private Workbook workbook;
    private Map<Integer, List<String>> data;

    public TestExcel() {
        //loadFile("/test-data/FOIA2026-72.xlsx");
        loadFile("/data/29508047 FOIA Fall 2025 Grade_Distribution_summary_by_term_course_and_final_grade .xlsx");
    }

    public boolean loadFile(String subpath) {
        try {
            //String filePath = path.substring(0, path.length() - 7).concat(subpath);
            String filePath = subpath;
            System.out.println("Started pulling in data from the path " + filePath);
            FileInputStream file = new FileInputStream(new File(filePath));
            Workbook workbook = new XSSFWorkbook(file);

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
        } catch(Exception e) {
            System.out.println("FAILED! Sheet file not found!");
            return false;
        }  
        return true;
    }

    public Map<Integer, List<String>> getAllData() {
        return data;
    }

    public List<String> getRow(Integer i) {
        return data.get(i);
    }

    public String getCell(Integer i, Integer j) {
        return getRow(i).get(j);
    }

    public List<String> getCol(Integer j) {
        List<String> column = new ArrayList<String>();
        for(int i = 0; i < data.size(); i++) {
            column.add(getCell(i, j));
        }
        return column;
    }

    public Map<String, String> getGrades(String subject, int number) {
        Map<String, String> grades = new HashMap<>();
        String numStr = String.valueOf(number);
        for(int i = 0; i < data.size(); i++) {
            if(!getCell(i, 1).equals(subject)) continue;
            if(!getCell(i, 3).equals(numStr)) continue;
            grades.put(getCell(i, 8), getCell(i, 9));
        }
        return grades;
    }
}