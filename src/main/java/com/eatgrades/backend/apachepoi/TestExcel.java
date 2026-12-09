package com.eatgrades.backend.apachepoi;

import org.springframework.stereotype.Repository;

import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.DateUtil;

import org.json.JSONObject;

import java.util.Map;
import java.util.HashMap;
import java.util.List;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Scanner;

import java.io.File;
import java.io.FileInputStream;

// Marks this class as a Spring-managed repository component
@Repository
public class TestExcel {
    //TODO make it so we switch to this when we build for individual not server
    //private String path = System.getProperty("user.dir");
    // ^ Used in localhost testing | v Used in server implementation
    private String path = getPath();

    private JSONObject configFile;

    private Map<Integer, List<String>> data;


    private Map<String, String> courseTitles;
        //Map of Course : Title
    private Map<String, List<String>> courseInstructorLists;
        //Map of Course : Instructors List
    private Map<String, List<String>> courseSectionLists;
        //Map of Course : Sections List

    // This looks miserable... I might just make it a large concatenated String Key : Integer instead for these 3.
    private Map<String, Map<String, Map<String, Integer>>> gradesBySemester; 
        //Map of Course : (Map of Semester : (Map of Grade : Count))
    private Map<String, Map<String, Map<String, Integer>>> gradesByInstructor; 
        //Map of Course : (Map of Instructor : (Map of Grade : Count))
    private Map<String, Map<String, Map<String, Integer>>> gradesBySection; 
        //Map of Course : (Map of {Semester}:{Section} : (Map of Grade : Count))

    public TestExcel() {
        courseTitles = new HashMap<>();
        courseInstructorLists = new HashMap<>();
        courseSectionLists = new HashMap<>();
        gradesBySemester = new HashMap<>();
        gradesByInstructor = new HashMap<>();
        gradesBySection = new HashMap<>();
        System.out.println(System.getProperty("user.dir"));
        //path = path.substring(0, path.length() - 7); // Used in localhost testing ONLY
        String[] datasheets = getValidSheetList(path.concat("/test-data"));
        for(String s : datasheets) {
            datasheetParse(path.concat("/test-data"), s);
        }
        /*
        sheetParser(path.concat("/test-data/MTU_2019_Fall_to_2023_Spring.xlsx"), 1, "0", 1, 2, 3, 4, 5, 6, 7);
        sheetParser(path.concat("/test-data/MTU_2023_Summer_to_2023_Fall.xlsx"), 1, "Fall_2023", 3, 4, 5, 6, 7, 2, 8);
        sheetParser(path.concat("/test-data/MTU_2024_Spring.xlsx"), 1, "Spring_2024", 1, 2, 3, 4, 5, 6, 7);
        sheetParser(path.concat("/test-data/MTU_2024_Summer.xlsx"), 1, "Summer_2024", 1, 3, 4, 5, 6, 7, 8);
        sheetParser(path.concat("/test-data/MTU_2024_Fall.xlsx"), 1, "Fall_2024", 1, 3, 4, 5, 6, 7, 8);
        sheetParser(path.concat("/test-data/MTU_2025_Spring.xlsx"), 1, "Spring_2025", 1, 3, 4, 5, 6, 7, 8);
        sheetParser(path.concat("/test-data/MTU_2025_Summer.xlsx"), 6, "Summer_2025", 1, 3, 4, 5, 6, 8, 9);
        sheetParser(path.concat("/test-data/MTU_2025_Fall.xlsx"), 1, "Fall_2025", 1, 3, 4, 5, 6, 8, 9);
        sheetParser(path.concat("/test-data/MTU_2026_Spring.xlsx"), 1, "Spring_2026", 1, 2, 3, 4, 5, 6, 7);
        sheetParser(path.concat("/test-data/MTU_2026_Summer.xlsx"), 1, "Summer_2026", 1, 2, 3, 4, 5, -7, -23);
        */
        configFile = null;
        data = new HashMap<>(); // Flushing un-needed data, /sheet mapping will be removed later.
        //loadFile("/test-data/FOIA2026-72.xlsx");
        //loadFile("/data/29508047 FOIA Fall 2025 Grade_Distribution_summary_by_term_course_and_final_grade .xlsx");
    }

    public void datasheetParse(String root, String name) {
        String sheetPath = root + "/" + name;
        String configPath = root + "/config-" + name + ".json";
        if(!loadJSON(configPath)) {
            System.out.println("FAILED PARSE -> " + configPath);
            return;
        }
        try{
            JSONObject args = configFile.getJSONObject("args");
            sheetParser(
                sheetPath,
                args.getInt("dataBegins"), 
                args.getString("termColumn"), 
                args.getInt("subjectColumn"), 
                args.getInt("courseColumn"), 
                args.getInt("titleColumn"), 
                args.getInt("sectionColumn"), 
                args.getInt("instructorColumn"), 
                args.getInt("gradeNameColumn"), 
                args.getInt("gradeCountColumn")
            );
        } catch(Exception e) {
            System.out.println("Invalid args configuration -> " + configPath);
            return;
        }
    }

    public boolean loadJSON(String path) {
        try{
            configFile = new JSONObject(new Scanner(new File(path)).useDelimiter("\\Z").next());
            return true;
        }catch(Exception e) {
            return false;
        }
    }

    /** Sheet parser that collects the data into respective buckets for easier search.
     *  @param path The filepath to be used.
     *  @param dataBegins The index of the row where data begins (note, starts from 0 instead of 1)
     *  @param termColumn The string integer column for the term (ex: "Fall_2026" or "1"). If not parsable as int, then used directly as the term title.
     *  @param subjectColumn The column for the subject code (ex: CS). If negative, is skipped in forming final course codes.
     *  @param courseColumn The column for the course number (ex: 3141). If negative, is skipped in forming final course codes.
     *  @param titleColumn The column for the course title (ex: Team Software Project). If negative, copy from "{subjectCode}-{courseNum}"
     *  @param sectionColumn The column for the section code (ex: R01). If negative, all courses have section code "0"
     *  @param instructorColumn The column for the instructor name (ex: Al-Ratrout, Serein). If negative, all courses have null-string instructor "".
     *  @param gradeNameColumn The column for the grade names (ex: AB). If negative, then -(X + 1) is the inclusive start of row-long grade mapping
     *      where gradeNames are obtained from row (dataBegins - 1, or default to the int index if out of bounds). For example, X = -1 means inclusive
     *      from column A. X = -7 means inclusive from column G.
     *  @param gradeCountColumn The column for the grade count (ex: 1). If negative, then -(Y + 1) is the inclusive end of row-long grade mapping.
     *      This is paired with a negative gradeNameColumns. If one is negative and the other isn't, the method fails. Considering the test data 
     *      MTU_2026_Summer.xlsx, X = -7 (G) and Y = -23 (W). METHOD FAIL NOT IMPLEMENTED FOR SPRINT 2...
     *  @return Success condition.
     */
    public boolean sheetParser(String path, int dataBegins, String termColumn, int subjectColumn, int courseColumn, int titleColumn, int sectionColumn, int instructorColumn, int gradeNameColumn, int gradeCountColumn) {
        if(!loadFile(path)) return false;
        for(int i = dataBegins; i < data.size(); i++) {
            List<String> row = data.get(i);

            String rowTerm = termColumn;

            try {
                rowTerm = row.get(Integer.valueOf(termColumn));
            } catch(Exception e) {
            }

            rowTerm = translateStr("termColumn", rowTerm);

            int courseNumber = 9999;
            try {
                courseNumber = Double.valueOf(row.get(courseColumn)).intValue();
            } catch(Exception e) {
                System.out.println("Bad Parse -> \"" + row.get(courseColumn) + "\"");
            }

            String courseName = translateStr("subjectColumn", row.get(subjectColumn)) + "-" + courseNumber;
            courseTitles.put(courseName, row.get(titleColumn));

            String instructorName = row.get(instructorColumn).trim();
            if(!courseInstructorLists.containsKey(courseName)) courseInstructorLists.put(courseName, new ArrayList<>());
            List<String> instructorList = courseInstructorLists.get(courseName);
            if(!instructorList.contains(instructorName)) instructorList.add(instructorName);

            String sectionName = rowTerm + ":" + row.get(sectionColumn);
            if(!courseSectionLists.containsKey(courseName)) courseSectionLists.put(courseName, new ArrayList<>());
            List<String> sectionList = courseSectionLists.get(courseName);
            if(!sectionList.contains(sectionName)) sectionList.add(sectionName);

            String gradeName = "";
            int gradeCount = 0;

            if(gradeNameColumn < 0) {
                for(int j = -(gradeNameColumn + 1); j < -gradeCountColumn; j++) {
                    gradeName = data.get(dataBegins - 1).get(j);
                    try {
                    gradeCount = Double.valueOf(row.get(j)).intValue();
                    } catch(Exception e) {
                        System.out.println("Bad Parse -> \"" + row.get(j) + "\"");
                    }
                    //System.out.println(j + " / " + gradeName + "\t: " + row.get(j) + " -> " + gradeCount);
                    if(gradeCount == 0) continue;
                    addGradesBySemester(courseName, rowTerm, gradeName, gradeCount);
                    addGradesByInstructor(courseName, instructorName, gradeName, gradeCount);
                }
                continue;
            }

            gradeName = row.get(gradeNameColumn);
            gradeCount = 0;
            try {
                gradeCount = Double.valueOf(row.get(gradeCountColumn)).intValue();
            } catch(Exception e) {
                System.out.println("Bad Parse -> \"" + row.get(gradeCountColumn) + "\"");
            }
            
            addGradesBySemester(courseName, rowTerm, gradeName, gradeCount);
            addGradesByInstructor(courseName, instructorName, gradeName, gradeCount);
            addGradesBySection(courseName, sectionName, gradeName, gradeCount);
        }
        return true;
    }

    public String translateStr(String sourceColumn, String input) {
        try{
            //String thing = configFile.getJSONObject("translations").getJSONObject(sourceColumn).getString(input); 
            //System.out.println(input + " -> " + thing);
            return configFile.getJSONObject("translations").getJSONObject(sourceColumn).getString(input);
        }catch (Exception e) {
            return input;
        }
    }

    public int translateInt(String sourceColumn, String input) {
        try{
            return configFile.getJSONObject("translations").getJSONObject(sourceColumn).getInt(input);
        }catch (Exception e) {
            try{
                return Integer.valueOf(input);
            }catch (Exception e2) {
                return -1;
            }
        }
    }

    public void addGradesBySemester(String courseName, String termColumn, String gradeName, int gradeCount) {
        if(!gradesBySemester.containsKey(courseName)) gradesBySemester.put(courseName, new HashMap<>());
        Map<String, Map<String, Integer>> termMap = gradesBySemester.get(courseName);

        if(!termMap.containsKey("Sum")) termMap.put("Sum", new HashMap<>());
        Map<String, Integer> sumMap = termMap.get("Sum");
        if(!termMap.containsKey(termColumn)) termMap.put(termColumn, new HashMap<>());
        Map<String, Integer> gradeMap = termMap.get(termColumn);

        gradeMap.put(gradeName, Integer.sum(gradeMap.getOrDefault(gradeName, 0), gradeCount));
        sumMap.put(gradeName, Integer.sum(sumMap.getOrDefault(gradeName, 0), gradeCount));
    }

    public void addGradesByInstructor(String courseName, String instructorColumn, String gradeName, int gradeCount) {
        if(!gradesByInstructor.containsKey(courseName)) gradesByInstructor.put(courseName, new HashMap<>());
        Map<String, Map<String, Integer>> instrMap = gradesByInstructor.get(courseName);

        if(!instrMap.containsKey("Sum")) instrMap.put("Sum", new HashMap<>());
        Map<String, Integer> sumMap = instrMap.get("Sum");
        if(!instrMap.containsKey(instructorColumn)) instrMap.put(instructorColumn, new HashMap<>());
        Map<String, Integer> gradeMap = instrMap.get(instructorColumn);

        gradeMap.put(gradeName, Integer.sum(gradeMap.getOrDefault(gradeName, 0), gradeCount));
        sumMap.put(gradeName, Integer.sum(sumMap.getOrDefault(gradeName, 0), gradeCount));
    }

    public void addGradesBySection(String courseName, String sectionName, String gradeName, int gradeCount) {
        if(!gradesBySection.containsKey(courseName)) gradesBySection.put(courseName, new HashMap<>());
        Map<String, Map<String, Integer>> sectMap = gradesBySection.get(courseName);

        if(!sectMap.containsKey("Sum")) sectMap.put("Sum", new HashMap<>());
        Map<String, Integer> sumMap = sectMap.get("Sum");
        if(!sectMap.containsKey(sectionName)) sectMap.put(sectionName, new HashMap<>());
        Map<String, Integer> gradeMap = sectMap.get(sectionName);

        gradeMap.put(gradeName, Integer.sum(gradeMap.getOrDefault(gradeName, 0), gradeCount));
        sumMap.put(gradeName, Integer.sum(sumMap.getOrDefault(gradeName, 0), gradeCount));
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

    public Map<String, Map<String, Map<String, Integer>>> getGradesBySemester() {
        return gradesBySemester;
    }

    public Map<String, Map<String, Integer>> getGradesBySemester(String course) {
        return gradesBySemester.get(course.toUpperCase());
    }

    public Map<String, Map<String, Map<String, Integer>>> getGradesByInstructor() {
        return gradesByInstructor;
    }

    public Map<String, Map<String, Integer>> getGradesByInstructor(String course) {
        return gradesByInstructor.get(course.toUpperCase());
    }

    public Map<String, Map<String, Map<String, Integer>>> getGradesBySection() {
        return gradesBySection;
    }

    public Map<String, Map<String, Integer>> getGradesBySection(String course) {
        return gradesBySection.get(course.toUpperCase());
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

    public Map<String, Integer> getGrades(String subject, int number) {
        Map<String, String> grades = new HashMap<>();
        String numStr = String.valueOf(number);
        for(int i = 0; i < data.size(); i++) {
            if(!getCell(i, 1).equals(subject)) continue;
            if(!getCell(i, 3).equals(numStr)) continue;
            grades.put(getCell(i, 8), getCell(i, 9));
        }
        System.out.println("Old Grades were -> " + grades);
        Map<String, Integer> gradeSet = gradesBySemester.get(subject.toUpperCase() + "-" + number).get("Fall 2025");
        System.out.println("New Grades are -> " + gradeSet);
        return gradeSet;
    }

    public Map<String, Integer> getSemesterGrades(String course, String semester) {
        try {
            return gradesBySemester.get(course.toUpperCase()).get(semester);
        } catch(Exception e) {
            System.out.println("Bad Attempt for getSemesterGrades (" + course + " , " + semester + ")");
            return null;
        }
    }

    public Map<String, Integer> getInstrutorGrades(String course, String instructor) {
        try {
            return gradesByInstructor.get(course.toUpperCase()).get(instructor);
        } catch(Exception e) {
            System.out.println("Bad Attempt for getInstrutorGrades with (" + course + " , " + instructor + ")");
            return null;
        }
    }

    public Map<String, Integer> getSectionGrades(String course, String semester, String section) {
        try {
            return gradesByInstructor.get(course.toUpperCase()).get(semester + ":" + section);
        } catch(Exception e) {
            System.out.println("Bad Attempt for getSectionGrades with (" + course + " , " + semester + ":" + section + ")");
            return null;
        }
    }

    public String getCourseName(String course) {
        try {
            return courseTitles.get(course.toUpperCase());
        } catch(Exception e) {
            System.out.println("Bad Attempt for getCourseName with " + course + ".");
            return "";
        }
    }

    public List<String> getInstrutorList(String course) {
        try {
            return courseInstructorLists.get(course.toUpperCase());
        } catch(Exception e) {
            System.out.println("Bad Attempt for getInstrutorList with " + course + ".");
            return null;
        }
    }

    public List<String> getSectionList(String course) {
        try {
            return courseSectionLists.get(course.toUpperCase());
        } catch(Exception e) {
            System.out.println("Bad Attempt for getSectionList with " + course + ".");
            return null;
        }
    }

    public String[] getValidSheetList(String path) {
        File folder;
        try {
            folder = new File(path);
            if(!folder.isDirectory()) {
                System.out.println("FAILED! Path not folder!");
                return new String[0];
            }
        } catch(Exception e) {
            System.out.println("FAILED! Folder not found!");
            return new String[0];
        }
        System.out.println("Directory Name -> " + folder.getName());  
        File[] fileArr = folder.listFiles();
        if(fileArr == null) return new String[0];
        String[] fileNames = new String[fileArr.length];
        for(int i = 0; i < fileArr.length; i++) {
            if(fileArr[i].isDirectory()) continue;
            fileNames[i] = fileArr[i].getName();
        }
        Arrays.sort(fileNames);
        ArrayList<String> retNames = new ArrayList<>();

        for(String s : fileNames) {
            if(s == null) continue;
            System.out.println("File Name -> " + s);
            if(s.startsWith("config-") && s.endsWith(".json")) {
                String sourceName = s.substring(7, s.length() - 5);
                if(Arrays.binarySearch(fileNames, sourceName) < 0) continue;
                retNames.add(sourceName);
                System.out.println("  is Valid Source to -> " + sourceName);
            }
        }
        System.out.println(retNames);
        return retNames.toArray((new String[0]));
    }
    public String getPath() {
        boolean onProduction = false;
        String path = "/data";
        if (!onProduction) {

            path = System.getProperty("user.dir");
            path.substring(0, path.length() - 7);
        }
        return path;
    }
    
}