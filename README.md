# backend
EatGradesMTU Backend


This is the backend for the website [eatgradesmtu.com](https://eatgradesmtu.com) designed by Team 1  

The goal of this API is to give a public facing RESTful API to retrieve grade information from Michigan Technological University. 




# Quickstart:

The api main page is /sheet, any commands must be appended to it

/bySemester -> Returns all grades by course then semester
/bySemester/{course} -> Returns a single courses grade by semester

/byInstructor -> Returns all grades by course then instructor
/byInstructor/{course} -> Returns a single courses grade by instructor

/bySection -> Returns all grades by course, then by section
/bySection/{course} -> Returns a single courses grade by section

/{course}/s={term} -> Returns grades for a course by term (or SUM)
/{course}/i={instructor} -> Returns grades for a course by an insturctor (or SUM)
/{course}/getName -> Gets the name of a course
/{course}/getInstructors -> Gets a list of every instructor from a course
/{course}/getSections -> Gets all sections for a course

/{course}/s={term}/sect={section} -> Returns all courses grade by section and semester



For adding data, if you are running the API locally add all .json and .xlsx to ./test-data
alternatively under the getPath() function set the "inProduction" variable to true to have the software look to the /data directory, this is useful if the software is in a container

Data is split between the source xlsx retrieved from [foia.grades.lcc/schools/mtu/requests](https://foia.grades.llc/schools/mtu/requests), then converted with the accompanying {filename}.json translation instruction that points each coloumn to its correct tag, please look at one of the provided .json files for an example.





DEV INFORMATION REGARDING SHEETS :
  For now, I will be designing relative to FOIA Fall 2025 sheet. 
  FOIA2026-72 (Spring 2025) will be saved for compatability functionality design in future sprints.
  -Isaac Kellogg
