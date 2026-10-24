package com.eatgrades.backend;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

import java.io.File;

@SpringBootApplication
public class BackendApplication {

	public static void main(String[] args) {
		SpringApplication.run(BackendApplication.class, args);

		// Testing for Excel Path
        String path = System.getProperty("user.dir");
        System.out.println("OPER. PATH -> " + path); // The execution directory
        System.out.println("EXCEL PATH -> " + path
        	.concat("/test-data/29508047 FOIA Fall 2025 Grade_Distribution_summary_by_term_course_and_final_grade .xlsx"));
        // Could use an absolute path, and that is likely better. Just testing an alternative.
		// ^^^ idk how it showed on Linux but on the superior unix-based OS MacOS it didnt work and tried this instead 
	}

}
