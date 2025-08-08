# Database Scaffold Generator

## Overview

**Database Scaffold Generator** is a Java Swing-based application that automatically generates a complete **Spring Boot project scaffold** from your database tables. It includes all essential components to kickstart your web application development:

- Entity classes  
- Repository interfaces  
- Service classes  
- Controllers  
- Thymeleaf templates  
- Configuration files  
- Menu system

---

## Prerequisites

- Java 17 or higher  
- MySQL or SQLite database  
- Internet connection (for downloading Maven dependencies)

---

## How to Use the UI

### 1. Launch the Application
Run the `DatabaseScaffoldGenerator` class. A main window will appear with database connection settings.

### 2. Configure Database Connection

- Select database type: **MySQL** or **SQLite**
- Enter connection details:

#### For MySQL:
- Host (default: `localhost`)
- Port (default: `3306`)
- Database name:sakila
- Username (default: `root`)
- Password: your db password

#### For SQLite:
- Absolute path to your `.db` file

Click the **"Connect"** button after filling in the details.

### 3. Set Project Options

- Enter base Java package (e.g., `com.example.demo`)
- Choose the project root directory (where the project will be generated)
- Select a table from the dropdown (visible after successful connection)

### 4. Configure Scaffold Options

Choose additional features:

- ☑ **Include Pagination** – Adds pagination to controller and templates  
- ☑ **Include Validation** – Adds form validation and JSR-303 annotations  

### 5. Generate Scaffold

Click **"Generate Full Scaffold"** to generate the complete Spring Boot application.

---

## Generated Project Structure
Generated Project Structure

- project-root/
  - src/
    - main/
      - java/
        - com/
          - example/
            - config/
            - controller/
            - model/
            - repository/
            - service/
            - Application.java
      - resources/
        - static/
        - templates/
          - entity-name/    (CRUD views)
          - homefolder/
          - layout.html
        - application.properties
  - pom.xml
l



