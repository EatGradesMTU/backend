package com.eatgrades.backend.controller;

import java.io.IOException;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;

import org.apache.catalina.connector.Response;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import com.eatgrades.backend.apachepoi.TestExcel;
import java.util.Map;
import java.util.List;

// Marks this class as a REST controller
@RestController
@RequestMapping("/sheet")
public class BackendController {

    private final TestExcel gradesheet;

    public BackendController(TestExcel gradesheet) {
        this.gradesheet = gradesheet;
    }

    /**
     * Deprecated mapping reliant on the class variable data.
     * This dataset is flushed in favor of more modern data accesses.
     * This mapping only returns empty data printouts.
     */
    @GetMapping
    public Map<Integer, List<String>> getSheet() {
        return gradesheet.getAllData();
    }

    /**
     * Calls getGradesBySemester()
     */
    @GetMapping("/bySemester")
    public ResponseEntity<Map<String, Map<String, Map<String, Integer>>>> gradesBySemester() {
        return ResponseEntity.ok(gradesheet.getGradesBySemester());
    }

    /**
     * Calls getGradesBySemester() for {courseName}
     * 
     * @param courseName The name of the course to search by
     */
    @GetMapping("/bySemester/{courseName}")
    public ResponseEntity<Map<String, Map<String, Integer>>> gradesBySemester(@PathVariable String courseName) {
        return ResponseEntity.ok(gradesheet.getGradesBySemester(courseName));
    }

    /**
     * Calls getGradesByInstructor()
     */
    @GetMapping("/byInstructor")
    public ResponseEntity<Map<String, Map<String, Map<String, Integer>>>> gradesByInstructor() {
        return ResponseEntity.ok(gradesheet.getGradesByInstructor());
    }

    /**
     * Calls getGradesByInstructor() for {courseName}
     * 
     * @param courseName The name of the course to search by
     */
    @GetMapping("/byInstructor/{courseName}")
    public ResponseEntity<Map<String, Map<String, Integer>>> gradesByInstructor(@PathVariable String courseName) {
        return ResponseEntity.ok(gradesheet.getGradesByInstructor(courseName));
    }

    /**
     * Calls getGradesBySection()
     */
    @GetMapping("/bySection")
    public ResponseEntity<Map<String, Map<String, Map<String, Integer>>>> gradesBySection() {
        return ResponseEntity.ok(gradesheet.getGradesBySection());
    }

    /**
     * Calls getGradesBySection() for {courseName}
     * 
     * @param courseName The name of the course to search by
     */
    @GetMapping("/bySection/{courseName}")
    public ResponseEntity<Map<String, Map<String, Integer>>> gradesBySection(@PathVariable String courseName) {
        return ResponseEntity.ok(gradesheet.getGradesBySection(courseName));
    }

    /**
     * Deprecated mapping reliant on the class variable data.
     * This dataset is flushed in favor of more modern data accesses.
     * This mapping only returns empty data printouts.
     */
    @GetMapping("/row={row}")
    public ResponseEntity<List<String>> getRow(@PathVariable Integer row) {
        System.out.println(row);
        return ResponseEntity.ok(gradesheet.getRow(row));
    }

    /**
     * Deprecated mapping reliant on the class variable data.
     * This dataset is flushed in favor of more modern data accesses.
     * This mapping only returns empty data printouts.
     */
    @GetMapping("/col={col}")
    public ResponseEntity<List<String>> getCol(@PathVariable Integer col) {
        System.out.println(col);
        return ResponseEntity.ok(gradesheet.getCol(col));
    }

    /**
     * Deprecated mapping reliant on the class variable data.
     * This dataset is flushed in favor of more modern data accesses.
     * This mapping only returns empty data printouts.
     */
    @GetMapping("/{tile}")
    public ResponseEntity<String> getCell(@PathVariable String tile) {
        //System.out.println(tile);
        int[] vals = getIndices(tile);
        //System.out.println(vals);
        if(vals.length < 2) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(gradesheet.getCell(vals[0], vals[1]));
    }

    /**
     * Deprecated mapping reliant on the class variable data.
     * This dataset is flushed in favor of more modern data accesses.
     * This mapping only returns empty data printouts.
     */
    @GetMapping("/{subject}/{number}")
    public ResponseEntity<Map<String, Integer>> getGrades(@PathVariable String subject, @PathVariable Integer number) {
        System.out.println("subject : " + subject + "-" + String.valueOf(number));
        return ResponseEntity.ok(gradesheet.getGrades(subject, number));
    }

    /**
     * Calls getSemesterGrades() for {course}
     * 
     * @param course The course.
     * @param semester The semester (Form ex: "Fall_2025")
     * @return Map of GradeName:Count pairs. (Form ex: "A": 10)
     */
    @GetMapping("/{courseName}/s={semester}")
    public ResponseEntity<Map<String, Integer>> getGrades(@PathVariable String courseName, @PathVariable String semester) {
        return ResponseEntity.ok(gradesheet.getSemesterGrades(courseName, semester));
    }

    /**
     * Calls getInstrutorGrades() for {course}
     * 
     * @param course The course.
     * @param semester The instructor (Form ex: "Al-Ratrout, Serein")
     * @return Map of GradeName:Count pairs. (Form ex: "A": 10)
     */
    @GetMapping("/{courseName}/i={instructor}")
    public ResponseEntity<Map<String, Integer>> getInstrutorGrades(@PathVariable String courseName, @PathVariable String instructor) {
        return ResponseEntity.ok(gradesheet.getInstrutorGrades(courseName, instructor.replace("%20"," ")));
    }

    /**
     * Calls getSectionGrades() for {course}
     * 
     * @param course The course.
     * @param semester The semester (Form ex: "Fall_2025")
     * @param section The section (Form ex: "R01")
     * @return Map of GradeName:Count pairs. (Form ex: "A": 10)
     */
    @GetMapping("/{courseName}/s={semester}/sect={section}")
    public ResponseEntity<Map<String, Integer>> getInstrutorGrades(@PathVariable String courseName, @PathVariable String semester, @PathVariable String section) {
        return ResponseEntity.ok(gradesheet.getSectionGrades(courseName, semester, section));
    }

    /**
     * Calls getCourseName() for {course}
     * 
     * @param course The course.
     * @return The titular name of the course in form like "Team Software Project"
     */
    @GetMapping("/{course}/getName")
    public ResponseEntity<String> getCourseName(@PathVariable String course) {
        return ResponseEntity.ok(gradesheet.getCourseName(course));
    }

    /**
     * Calls getInstrutorList() for {course}
     * 
     * @param course The course.
     * @return The list of all instructors in form like "Al-Ratrout, Serein"
     */
    @GetMapping("/{course}/getInstructors")
    public ResponseEntity<List<String>> getInstrutorList(@PathVariable String course) {
        return ResponseEntity.ok(gradesheet.getInstrutorList(course));
    }


    /**
     * Calls getSectionList() for {course}
     * 
     * @param course The course.
     * @return The list of all sections in form like "Fall_2025:R01"
     */
    @GetMapping("/{course}/getSections")
    public ResponseEntity<List<String>> getSectionList(@PathVariable String course) {
        return ResponseEntity.ok(gradesheet.getSectionList(course));
    }

    /**
     * Converts a string of form "[i],[j]" into an array [i, j] for referencing
     * a data sheet cell.
     * 
     * @param in The input string of coordinates.
     * @return The array of points, or an empty array if not possible.
     */
    public int[] getIndices(String in) {
        String[] split = in.split(",", 2);
        if(split.length < 2) {
            return new int[0];
        }
        int i = -1;
        int j = -1;
        try {
            i = Integer.parseInt(split[0]);
            j = Integer.parseInt(split[1]);
        } catch(Exception e) {
            return new int[0];
        }
        return new int[]{i, j};
    }

    /**
     * @author Noah Sapelak
     * 
     * I, Isaac, have no idea how to document this. Please explain how this works.
     */
    @PostMapping("/set")
    // Theoretically could push "/test-data/FOIA2026-72.xlsx"
    // or push original "/test-data/29508047 FOIA Fall 2025 Grade_Distribution_summary_by_term_course_and_final_grade .xlsx"
    public ResponseEntity<String> setSheet(
            @RequestBody String path) {

        gradesheet.loadFile(path);

        // Returns HTTP 201 Created with the resource location
        return ResponseEntity.ok(path);
    }

    /**
     * @author Noah Sapelak
     * 
     * I, Isaac, have no idea how to document this. Please explain how this works.
     */
    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<String> uploadFile(@RequestParam("file") MultipartFile file) {
        if (file.isEmpty()) {
            return ResponseEntity.badRequest().body("Empty file");
        }
        try {

            String filename = file.getOriginalFilename();

            //Check for xslx or json
            if(!(filename == null || filename.endsWith(".xlsx") || filename.endsWith(".json"))) {
                System.out.println(filename);
                return ResponseEntity.status(HttpStatus.UNSUPPORTED_MEDIA_TYPE).body("Please upload valid xslx or json file");
            }

            // Ensure the upload directory exists
            Files.createDirectories(Paths.get(gradesheet.getPath().concat("/test-data")));

            //Save file to dir
            Path targetPath = Paths.get(gradesheet.getPath().concat("/test-data")).resolve(file.getOriginalFilename());
            Files.copy(file.getInputStream(), targetPath, StandardCopyOption.REPLACE_EXISTING);
            System.out.println("UPLOADING NEW DATA TO " + targetPath);
            String[] datasheets = gradesheet.getValidSheetList(gradesheet.getPath().concat("/test-data"));
            for(String s : datasheets) {
                gradesheet.datasheetParse(gradesheet.getPath().concat("/test-data"), s);
            }
            return ResponseEntity.ok("Uploaded: " + file.getOriginalFilename());
        } catch (IOException e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("Could not upload file: " + e.getMessage());
        }
    }
}