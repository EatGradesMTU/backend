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

/**
 * Manages all data which is accessed by the EatGradesMTU API. This class
 * contains a number of Maps storing various organizations of data pulled from
 * excel sheets. These sheets contain grade data commonly access through the
 * Freedom of Information Act. Refer to the documentation for datasheetParse()
 * and getValidSheetList() to learn how to properly add additional data to be
 * read by the program. There are a number of expected fields with some
 * flexibility as to where and how they are accessed.
 * 
 * Note that data files are expected to be .xlsx files with .json config files
 * of a similar name included (specifically config-[NAME].xlsx.json)
 * 
 * Methods within this class are what the API calls to interface with contained
 * data. Refer to BackendController.java for exact calls and how they are
 * traditionally accessed.
 * 
 * @author Isaac Kellogg
 */

// Marks this class as a Spring-managed repository component
@Repository
public class TestExcel {
    //TODO make it so we switch to this when we build for individual not server

    private String path = getPath();

    private JSONObject configFile;

    private Map<Integer, List<String>> data;


    private Map<String, String> courseTitles;
        //Map of Course : Title
    private Map<String, List<String>> courseInstructorLists;
        //Map of Course : Instructors List
    private Map<String, List<String>> courseSectionLists;
        //Map of Course : Sections List

    private Map<String, Map<String, Map<String, Integer>>> gradesBySemester; 
        //Map of Course : (Map of Semester : (Map of Grade : Count))
    private Map<String, Map<String, Map<String, Integer>>> gradesByInstructor; 
        //Map of Course : (Map of Instructor : (Map of Grade : Count))
    private Map<String, Map<String, Map<String, Integer>>> gradesBySection; 
        //Map of Course : (Map of {Semester}:{Section} : (Map of Grade : Count))

    /**
     * Constructor that instantiates TestExcel and conducts are preliminary
     * operations to ensure data is ready to be interfaced with. 
     * 
     * First instatiates all Maps, then prints the current directory. The
     * default design of this class is to be run on a server where the path
     * containing all data sheets is specified as simply /data/test-data. This
     * can be changed via a boolean toggle within the getPath() method to
     * a relative path.
     * 
     * Following this, a String array of all valid datasheets is compiled
     * within the above specified directory via getValidSheetList().
     * 
     * Then each String in the above array, pointing to some valid file, will
     * execute a parsing of the sheet, distributing its data across other
     * data structors contained in the class. This occurs via datasheetParse()
     * for each sheet.
     */
    public TestExcel() {
        courseTitles = new HashMap<>();
        courseInstructorLists = new HashMap<>();
        courseSectionLists = new HashMap<>();
        gradesBySemester = new HashMap<>();
        gradesByInstructor = new HashMap<>();
        gradesBySection = new HashMap<>();
        System.out.println(System.getProperty("user.dir"));
        
        String[] datasheets = getValidSheetList(path.concat("/test-data"));
        for(String s : datasheets) {
            datasheetParse(path.concat("/test-data"), s);
        }
        // The below was previous manual instantiation left as a reference point.
        // The omitted lines below have their equivalents encoded in config .json files.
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
    }

    /** 
     * A robust parsing algorithm which relies on a file pairing of a .xlsx
     * data sheet and a .json config file. For a data sheet of name [NAME],
     * including its file extension, there must be a json file named 
     * "config-[NAME].json".
     * 
     * The config file will first be loaded, and this method will fail if
     * loading was unsuccessful. "FAILED PARSE -> [Path]" will also be
     * printed out to the console.
     * 
     * Then, the sheet will be parsed via sheetParser() using the sheetPath
     * specified by [root]/[name] as well as argument fields from the config.
     * 
     * The config file is expected to have a key "args" paired with a
     * dictionary with the following keys and associated data types:
     * 
     * "dataBegins" : INT
     * "termColumn" : STRING
     * "subjectColumn" : INT
     * "courseColumn" : INT
     * "titleColumn" : INT
     * "sectionColumn" : INT
     * "instructorColumn" : INT
     * "gradeNameColumn" : INT
     * "gradeCountColumn" : INT
     * 
     * The details of what each entry specifies can be learned via the param
     * documentation of sheetParser() method.
     * 
     * @param root The root directory containing all data files
     * @param name The name of the data file (including the .xlsx extension)
     */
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

    /**
     * Attempts to load the JSON file specified by the path. This is done via
     * org.json. The output is saved to the class variable configFile on a
     * success. The success state is also returned by the method as a boolean.
     * 
     * @param path The filepath of the JSON file
     * @return Sucess condition
     */
    public boolean loadJSON(String path) {
        try{
            configFile = new JSONObject(new Scanner(new File(path)).useDelimiter("\\Z").next());
            return true;
        }catch(Exception e) {
            return false;
        }
    }

    /**
     * Sheet parser that collects the data into respective buckets for easier 
     * search.
     * 
     * Data is collected from various columns specified by the parameters and 
     * translated as needed by the config JSON specification.
     * 
     * Currently, only the termColumn and courseColumn are translated to
     * resolve immediate issues with data provided from MTU by GradesLLC.
     * 
     * The following class variables are mutated accoridngly:
     * courseTitles
     * courseInstructorLists
     * courseSectionLists
     * gradesBySemester
     * gradesByInstructor
     * gradesBySection
     * 
     * @param path The filepath to be used.
     * @param dataBegins The index of the row where data begins (note, starts from 0 instead of 1)
     * @param termColumn The string integer column for the term (ex: "Fall_2026" or "1"). If not parsable as int, then used directly as the term title.
     * @param subjectColumn The column for the subject code (ex: CS). If negative, is skipped in forming final course codes.
     * @param courseColumn The column for the course number (ex: 3141). If negative, is skipped in forming final course codes.
     * @param titleColumn The column for the course title (ex: Team Software Project). If negative, copy from "{subjectCode}-{courseNum}"
     * @param sectionColumn The column for the section code (ex: R01). If negative, all courses have section code "0"
     * @param instructorColumn The column for the instructor name (ex: Al-Ratrout, Serein). If negative, all courses have null-string instructor "".
     * @param gradeNameColumn The column for the grade names (ex: AB). If negative, then -(X + 1) is the inclusive start of row-long grade mapping
     *     where gradeNames are obtained from row (dataBegins - 1, or default to the int index if out of bounds). For example, X = -1 means inclusive
     *     from column A. X = -7 means inclusive from column G.
     * @param gradeCountColumn The column for the grade count (ex: 1). If negative, then -(Y + 1) is the inclusive end of row-long grade mapping.
     *     This is paired with a negative gradeNameColumns. If one is negative and the other isn't, the method fails. Considering the test data 
     *     MTU_2026_Summer.xlsx, X = -7 (G) and Y = -23 (W). METHOD FAIL NOT IMPLEMENTED FOR SPRINT 2...
     * @return Success condition.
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

            String instructorName = row.get(instructorColumn).trim().replace(".", "");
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

    /**
     * Uses the associated config file of a data sheet to attempt to translate 
     * a string.
     * 
     * Config files may have a "translations" key paired to another dictionary
     * of String:Dictionary pairs, where each string is some column name as
     * specified by the args of sheetParser() method.
     * 
     * Within each of these further-nested dictionaries is a series of
     * String:String pairs of input to translated output.
     * 
     * If the translations key does not exist, or if the source column isn't in
     * the translations dictionary, or if the column translation dictionary
     * does not have the specified input, then it is assumed that there is no
     * translation needed and the original input is returned.
     * 
     * @param sourceColumn The name of the translation column in config translations
     * @param input The input string to be translated
     * @return The output translated string, or the original string if no valid translation exists.
     */
    public String translateStr(String sourceColumn, String input) {
        try{
            //String thing = configFile.getJSONObject("translations").getJSONObject(sourceColumn).getString(input); 
            //System.out.println(input + " -> " + thing);
            return configFile.getJSONObject("translations").getJSONObject(sourceColumn).getString(input);
        }catch (Exception e) {
            return input;
        }
    }

    /**
     * Refer to translateStr(). Functions in an identical manner but expects a
     * String:int translation, typically for turning string nums to proper int.
     * 
     * Note, this method assumes a necessary int output. If the original string
     * cannot be converted to an int itself, a -1 is returned.
     * 
     * @param sourceColumn The name of the translation column in config translations
     * @param input The input string to be translated
     * @return The output translated string, or the original string if no valid translation exists, or -1 if the input is not valid.
     */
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

    /**
     * Saves a certain set of semester grade data into the appropriate mapping.
     * 
     * If keys for the required semester or grade do not exist, new ones are
     * created. Otherwise, the new grade count is added on top.
     * 
     * A Sum key is also maintained. 
     * 
     * @param courseName The name of the course (Form ex: "CS-3141")
     * @param termColumn The term name, or semester (Form ex: "Fall_2025")
     * @param gradeName The grade string name (Form ex: "A")
     * @param gradeCount The grade numeric cont (Form ex: 10)
     */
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

    /**
     * Saves a certain set of instructor grade data into the appropriate mapping.
     * 
     * If keys for the required instructor or grade do not exist, new ones are
     * created. Otherwise, the new grade count is added on top.
     * 
     * A Sum key is also maintained. 
     * 
     * @param courseName The name of the course (Form ex: "CS-3141")
     * @param instructorColumn The instructor name (Form ex: "Al-Ratrout, Serein")
     * @param gradeName The grade string name (Form ex: "A")
     * @param gradeCount The grade numeric cont (Form ex: 10)
     */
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

    /**
     * Saves a certain set of section grade data into the appropriate mapping.
     * 
     * If keys for the required section or grade do not exist, new ones are
     * created. Otherwise, the new grade count is added on top.
     * 
     * A Sum key is also maintained. 
     * 
     * @param courseName The name of the course (Form ex: "CS-3141")
     * @param sectionName The section name for a term pre-concatenated (Form ex: "Fall_2025:R01")
     * @param gradeName The grade string name (Form ex: "A")
     * @param gradeCount The grade numeric cont (Form ex: 10)
     */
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

    /**
     * @author baeldung
     * Implementation sourced from https://www.baeldung.com/java-microsoft-excel
     * 
     * Loads the specified data sheet file to the class variable data.
     * 
     * If the file cannot be properly loaded for any reason, data remains as it
     * was before.
     * 
     * 
     * NOTE: data is flushed in the normal functionality of this class.
     * Accessing data should typically be done through other mappings.
     * 
     * @param subpath The file path of the datasheet
     * @return The success state
     */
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

    /**
     * Fetches all grade data of all courses sorted by semester.
     * Sections are like "Fall_2025"
     * 
     * @return A nested map of courses paired to maps of semesters paired to maps of grade counts.
     */
    public Map<String, Map<String, Map<String, Integer>>> getGradesBySemester() {
        return gradesBySemester;
    }

    /**
     * Fetches all grade data of a course sorted by semester.
     * Sections are like "Fall_2025"
     * 
     * @param course The name of the course
     * @return A nested map of courses paired to maps of semesters paired to maps of grade counts.
     */
    public Map<String, Map<String, Integer>> getGradesBySemester(String course) {
        return gradesBySemester.get(course);
    }

    /**
     * Fetches all grade data of all courses sorted by instructor.
     * Sections are like "Al-Ratrout, Serein".
     * 
     * @return A nested map of courses paired to maps of sections paired to maps of grade counts.
     */
    public Map<String, Map<String, Map<String, Integer>>> getGradesByInstructor() {
        return gradesByInstructor;
    }

    /**
     * Fetches all grade data of a course sorted by instructor.
     * Sections are like "Al-Ratrout, Serein".
     * 
     * @param course The name of the course
     * @return A nested map of courses paired to maps of sections paired to maps of grade counts.
     */
    public Map<String, Map<String, Integer>> getGradesByInstructor(String course) {
        return gradesByInstructor.get(course);
    }

    /**
     * Fetches all grade data of all courses sorted by section.
     * Sections are like "Fall_2025:R01", form [Semester]:[Section].
     * 
     * @return A nested map of courses paired to maps of sections paired to maps of grade counts.
     */
    public Map<String, Map<String, Map<String, Integer>>> getGradesBySection() {
        return gradesBySection;
    }

    /**
     * Fetches all grade data of a course sorted by section.
     * Sections are like "Fall_2025:R01", form [Semester]:[Section].
     * 
     * @param course The name of the course
     * @return A nested map of sections paired to maps of grade counts.
     */
    public Map<String, Map<String, Integer>> getGradesBySection(String course) {
        return gradesBySection.get(course);
    }

    /**
     * Deprecated method reliant on the class variable data.
     * This dataset is flushed in favor of more modern data accesses.
     * This method only returns empty data printouts.
     */
    public Map<Integer, List<String>> getAllData() {
        return data;
    }

    /**
     * Deprecated method reliant on the class variable data.
     * This dataset is flushed in favor of more modern data accesses.
     * This method only returns empty data printouts.
     */
    public List<String> getRow(Integer i) {
        return data.get(i);
    }

    /**
     * Deprecated method reliant on the class variable data.
     * This dataset is flushed in favor of more modern data accesses.
     * This method only returns empty data printouts.
     */
    public String getCell(Integer i, Integer j) {
        return getRow(i).get(j);
    }

    /**
     * Deprecated method reliant on the class variable data.
     * This dataset is flushed in favor of more modern data accesses.
     * This method only returns empty data printouts.
     */
    public List<String> getCol(Integer j) {
        List<String> column = new ArrayList<String>();
        for(int i = 0; i < data.size(); i++) {
            column.add(getCell(i, j));
        }
        return column;
    }

    /**
     * Deprecated method reliant on the class variable data.
     * This dataset is flushed in favor of more modern data accesses.
     * This method only returns empty data printouts.
     */
    public Map<String, Integer> getGrades(String subject, int number) {
        Map<String, String> grades = new HashMap<>();
        String numStr = String.valueOf(number);
        for(int i = 0; i < data.size(); i++) {
            if(!getCell(i, 1).equals(subject)) continue;
            if(!getCell(i, 3).equals(numStr)) continue;
            grades.put(getCell(i, 8), getCell(i, 9));
        }
        System.out.println("Old Grades were -> " + grades);
        Map<String, Integer> gradeSet = gradesBySemester.get(subject + "-" + number).get("Fall 2025");
        System.out.println("New Grades are -> " + gradeSet);
        return gradeSet;
    }

    /**
     * Fetches the grades of a given course based on semester.
     * 
     * "Bad Attempt" console print will occur on any failure.
     * 
     * @param course The course name (Form ex: "CS-3141")
     * @param semester The semester (Form ex: "Fall_2025")
     * @return Map of GradeName:Count pairs. (Form ex: "A": 10)
     */
    public Map<String, Integer> getSemesterGrades(String course, String semester) {
        try {
            return gradesBySemester.get(course).get(semester);
        } catch(Exception e) {
            System.out.println("Bad Attempt for getSemesterGrades (" + course + " , " + semester + ")");
            return null;
        }
    }

    /**
     * Fetches the grades of a given course based on instructor.
     * 
     * "Bad Attempt" console print will occur on any failure.
     * 
     * @param course The course name (Form ex: "CS-3141")
     * @param instructor The instructor (Form ex: "Al-Ratrout, Serein")
     * @return Map of GradeName:Count pairs. (Form ex: "A": 10)
     */
    public Map<String, Integer> getInstrutorGrades(String course, String instructor) {
        try {
            return gradesByInstructor.get(course).get(instructor);
        } catch(Exception e) {
            System.out.println("Bad Attempt for getInstrutorGrades with (" + course + " , " + instructor + ")");
            return null;
        }
    }

    /**
     * Fetches the grades of a given course based on semester and section.
     * 
     * "Bad Attempt" console print will occur on any failure.
     * 
     * @param course The course name (Form ex: "CS-3141")
     * @param semester The semester (Form ex: "Fall_2025")
     * @param section The section (Form ex: "R01")
     * @return Map of GradeName:Count pairs. (Form ex: "A": 10)
     */
    public Map<String, Integer> getSectionGrades(String course, String semester, String section) {
        try {
            return gradesBySection.get(course).get(semester + ":" + section);
        } catch(Exception e) {
            System.out.println("Bad Attempt for getSectionGrades with (" + course + " , " + semester + ":" + section + ")");
            return null;
        }
    }

    /**
     * Fetches the name of a given course.
     * 
     * "Bad Attempt" console print will occur on any failure.
     * 
     * @param course The course name (Form ex: "CS-3141")
     * @return The actual titular name (Form ex: "Team Software Project")
     */
    public String getCourseName(String course) {
        try {
            return courseTitles.get(course);
        } catch(Exception e) {
            System.out.println("Bad Attempt for getCourseName with " + course + ".");
            return "";
        }
    }

    /**
     * Fetches the name of all instructors for a given course.
     * 
     * "Bad Attempt" console print will occur on any failure.
     * 
     * @param course The course name (Form ex: "CS-3141")
     * @return A list of all instructor names (Form ex: "Al-Ratrout, Serein")
     */
    public List<String> getInstrutorList(String course) {
        try {
            return courseInstructorLists.get(course);
        } catch(Exception e) {
            System.out.println("Bad Attempt for getInstrutorList with " + course + ".");
            return null;
        }
    }

    /**
     * Fetches the name of all sections for a given course.
     * 
     * "Bad Attempt" console print will occur on any failure.
     * 
     * @param course The course name (Form ex: "CS-3141")
     * @return A list of all section String names (Form ex: "Fall_2025:R01")
     */
    public List<String> getSectionList(String course) {
        try {
            return courseSectionLists.get(course);
        } catch(Exception e) {
            System.out.println("Bad Attempt for getSectionList with " + course + ".");
            return null;
        }
    }

    /**
     * For the directory containing all necessary files, do a preliminary sweep
     * to find all valid data files and return them.
     * 
     * The method may initially fail if the file path does not lead to
     * something valid or that thing is a singular file and not a directory. In
     * both cases, an empty array will be returned and a response printed.
     * 
     * Otherwise, the method will scan an array of filenames to find those
     * which are config .json files that are associated with a valid source
     * data sheet.
     * 
     * Each file (not directory) will be printed via "File Name -> [name]". If
     * that file is a "config-[srcname].json" where a "[srcname]" file exists,
     * then "  is Valid Source to -> [srcname]" will be printed and that 
     * source name will be added to the final array as a valid data sheet.
     * 
     * @param path The file path to the directory containing all data files.
     * @return The array of file names which are valid data sheets.
     */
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

    /**
     * @author Noah Sapelak
     * 
     * Gets the path where data may be found. An internal boolean within the
     * method specificies whether this spring app is running "onProduction".
     * 
     * When this is true, the path is simply rooted at "/data".
     * 
     * When this is false, the current directory where the application jar was
     * booted from is used as a relative path. A dirty parent dir is used
     * by finding the substring of the path minus its last 7 characters. This
     * is due to the jar originally being in a "/target" directory which was
     * a sibling of "/test-data". So, this section of the string was removed
     * via substring for simplicity. This should be changed to something more
     * robust going forwared.
     * 
     * It should be noted that getPath() returns a "directory which houses a
     * directory" and the path provided should route to a directory containing
     * "/test-data" where all data and config files are located. This is also
     * a relic of localhost testing. The documentation writer, Isaac (who is
     * currently writing this), is responsible for this.
     * 
     * @return The path to the directory housing data directory
     */
    public String getPath() {
        boolean onProduction = true;
        String path = "/data";
        if (!onProduction) {

            path = System.getProperty("user.dir");
            path.substring(0, path.length() - 7);
        }
        return path;
    }
    
}