package com.example.scaffoldgenerator;

import javax.swing.*;
import java.awt.*;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.awt.event.ActionEvent;
import java.util.stream.Collectors;
import java.time.format.DateTimeFormatter;
import java.util.logging.Logger;
import java.util.logging.Level;

public class DatabaseScaffoldGenerator {
    private static final Logger LOGGER = Logger.getLogger(DatabaseScaffoldGenerator.class.getName());
    
    private JFrame frame;
    private JComboBox<String> dbTypeCombo;
    private JTextField hostField;
    private JTextField portField;
    private JTextField dbNameField;
    private JTextField usernameField;
    private JPasswordField passwordField;
    private JTextField packageField;
    private JTextField projectRootField;
    private JComboBox<String> tablesCombo;
    private JCheckBox paginationCheck;
    private JCheckBox validationCheck;
    private JButton generateBtn;
    private Connection connection;
    private String dbName;
    private String username;
    private String password;

    public DatabaseScaffoldGenerator() {
        initialize();
    }

    private void initialize() {
        frame = new JFrame("Database Scaffold Generator");
        frame.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        frame.setSize(800, 600);
        frame.setLocationRelativeTo(null);

        JPanel mainPanel = new JPanel(new BorderLayout(10, 10));
        mainPanel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

        // Connection Panel with GridBagLayout
        JPanel connectionPanel = new JPanel(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 5, 5, 5);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.anchor = GridBagConstraints.WEST;

        gbc.gridx = 0; gbc.gridy = 0;
        connectionPanel.add(new JLabel("Database Type:"), gbc);
        gbc.gridx = 1;
        dbTypeCombo = new JComboBox<>(new String[]{"MySQL", "SQLite"});
        dbTypeCombo.setToolTipText("Select the database type");
        dbTypeCombo.addActionListener(e -> toggleConnectionFields());
        connectionPanel.add(dbTypeCombo, gbc);

        gbc.gridx = 0; gbc.gridy = 1;
        connectionPanel.add(new JLabel("Host:"), gbc);
        gbc.gridx = 1;
        hostField = new JTextField("localhost", 20);
        hostField.setToolTipText("Enter the database host");
        connectionPanel.add(hostField, gbc);

        gbc.gridx = 0; gbc.gridy = 2;
        connectionPanel.add(new JLabel("Port:"), gbc);
        gbc.gridx = 1;
        portField = new JTextField("3306", 20);
        portField.setToolTipText("Enter the database port");
        connectionPanel.add(portField, gbc);

        gbc.gridx = 0; gbc.gridy = 3;
        connectionPanel.add(new JLabel("Database:"), gbc);
        gbc.gridx = 1;
        dbNameField = new JTextField(20);
        dbNameField.setToolTipText("Enter the database name or SQLite file path");
        connectionPanel.add(dbNameField, gbc);

        gbc.gridx = 0; gbc.gridy = 4;
        connectionPanel.add(new JLabel("Username:"), gbc);
        gbc.gridx = 1;
        usernameField = new JTextField("root", 20);
        usernameField.setToolTipText("Enter the database username");
        connectionPanel.add(usernameField, gbc);

        gbc.gridx = 0; gbc.gridy = 5;
        connectionPanel.add(new JLabel("Password:"), gbc);
        gbc.gridx = 1;
        passwordField = new JPasswordField(20);
        passwordField.setToolTipText("Enter the database password");
        connectionPanel.add(passwordField, gbc);

        gbc.gridx = 0; gbc.gridy = 6;
        connectionPanel.add(new JLabel("Base Package:"), gbc);
        gbc.gridx = 1;
        packageField = new JTextField("com.example", 20);
        packageField.setToolTipText("Enter the base Java package for generated code");
        connectionPanel.add(packageField, gbc);

        gbc.gridx = 0; gbc.gridy = 7;
        connectionPanel.add(new JLabel("Project Root:"), gbc);
        gbc.gridx = 1;
        projectRootField = new JTextField(System.getProperty("user.dir"), 20);
        projectRootField.setToolTipText("Enter the root directory(copy paste folder path) for the Spring Boot project where pom.xml");
        connectionPanel.add(projectRootField, gbc);

        gbc.gridx = 0; gbc.gridy = 8; gbc.gridwidth = 2;
        gbc.fill = GridBagConstraints.NONE;
        gbc.anchor = GridBagConstraints.CENTER;
        JButton connectBtn = new JButton("Connect");
        connectBtn.setToolTipText("Connect to the database");
        connectBtn.addActionListener(this::connectToDatabase);
        connectionPanel.add(connectBtn, gbc);

        JPanel tablesPanel = new JPanel(new BorderLayout(5, 5));
        tablesPanel.setBorder(BorderFactory.createTitledBorder("Table Selection"));
        tablesPanel.add(new JLabel("Select Table:"), BorderLayout.NORTH);
        tablesCombo = new JComboBox<>(new String[]{"Select a table"});
        tablesCombo.setEnabled(false);
        tablesCombo.setToolTipText("Select a table to generate scaffold for");
        tablesPanel.add(tablesCombo, BorderLayout.CENTER);

        JPanel optionsPanel = new JPanel(new GridLayout(0, 1));
        optionsPanel.setBorder(BorderFactory.createTitledBorder("Scaffold Options"));
        paginationCheck = new JCheckBox("Include Pagination", true);
        paginationCheck.setToolTipText("Generate pagination support in controller and templates");
        validationCheck = new JCheckBox("Include Validation", true);
        validationCheck.setToolTipText("Generate validation annotations and form validation");
        optionsPanel.add(paginationCheck);
        optionsPanel.add(validationCheck);

        generateBtn = new JButton("Generate Full Scaffold");
        generateBtn.setToolTipText("Generate Spring Boot scaffold for the selected table");
        generateBtn.addActionListener(this::generateScaffold);
        generateBtn.setEnabled(false);

        JPanel bottomPanel = new JPanel(new BorderLayout());
        bottomPanel.add(optionsPanel, BorderLayout.CENTER);
        bottomPanel.add(generateBtn, BorderLayout.SOUTH);

        mainPanel.add(connectionPanel, BorderLayout.NORTH);
        mainPanel.add(tablesPanel, BorderLayout.CENTER);
        mainPanel.add(bottomPanel, BorderLayout.SOUTH);

        frame.add(mainPanel);
        frame.setVisible(true);
        toggleConnectionFields();
    }

    private void toggleConnectionFields() {
        boolean isSQLite = dbTypeCombo.getSelectedItem().equals("SQLite");
        hostField.setEnabled(!isSQLite);
        portField.setEnabled(!isSQLite);
        usernameField.setEnabled(!isSQLite);
        passwordField.setEnabled(!isSQLite);
        if (isSQLite) {
            usernameField.setText("");
            passwordField.setText("");
        } else {
            usernameField.setText("root");
        }
    }

    private void connectToDatabase(ActionEvent e) {
        String dbType = (String) dbTypeCombo.getSelectedItem();
        String host = hostField.getText().trim();
        String port = portField.getText().trim();
        dbName = dbNameField.getText().trim();
        username = usernameField.getText().trim();
        password = new String(passwordField.getPassword()).trim();

        try {
            if (dbType.equals("MySQL")) {
                if (host.isEmpty() || port.isEmpty() || dbName.isEmpty()) {
                    throw new IllegalArgumentException("Host, port, and database name are required for MySQL");
                }
                String url = "jdbc:mysql://" + host + ":" + port + "/" + dbName + "?useSSL=false&serverTimezone=UTC";
                connection = DriverManager.getConnection(url, username, password);
            } else {
                if (dbName.isEmpty()) {
                    throw new IllegalArgumentException("Database file path is required for SQLite");
                }
                String url = "jdbc:sqlite:" + dbName;
                connection = DriverManager.getConnection(url);
            }

            DatabaseMetaData metaData = connection.getMetaData();
            ResultSet tables = metaData.getTables(null, null, "%", new String[]{"TABLE"});
            
            tablesCombo.removeAllItems();
            List<String> tableNames = new ArrayList<>();
            while (tables.next()) {
                tableNames.add(tables.getString("TABLE_NAME"));
            }
            
            if (!tableNames.isEmpty()) {
                tablesCombo.addItem("Select a table");
                tableNames.forEach(tablesCombo::addItem);
                tablesCombo.setSelectedIndex(0);
                tablesCombo.setEnabled(true);
                generateBtn.setEnabled(true);
                JOptionPane.showMessageDialog(frame, "Connected successfully! Found " + tableNames.size() + " tables.", 
                    "Success", JOptionPane.INFORMATION_MESSAGE);
            } else {
                tablesCombo.addItem("Select a table");
                tablesCombo.setEnabled(false);
                generateBtn.setEnabled(false);
                JOptionPane.showMessageDialog(frame, "No tables found in database", 
                    "Information", JOptionPane.INFORMATION_MESSAGE);
            }
        } catch (SQLException | IllegalArgumentException ex) {
            tablesCombo.removeAllItems();
            tablesCombo.addItem("Select a table");
            tablesCombo.setEnabled(false);
            generateBtn.setEnabled(false);
            JOptionPane.showMessageDialog(frame, "Connection failed: " + ex.getMessage(),
                "Error", JOptionPane.ERROR_MESSAGE);
            LOGGER.log(Level.SEVERE, "Connection error", ex);
        }
    }

    private void generateScaffold(ActionEvent e) {
        String tableName = (String) tablesCombo.getSelectedItem();
        String basePackage = packageField.getText().trim();
        String projectRoot = projectRootField.getText().trim();

        if (tableName == null || tableName.equals("Select a table")) {
            JOptionPane.showMessageDialog(frame, "Please select a valid table",
                "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }

        if (basePackage.isEmpty()) {
            JOptionPane.showMessageDialog(frame, "Base package is required",
                "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }

        Path projectRootPath = Paths.get(projectRoot);
        try {
            if (!Files.exists(projectRootPath)) {
                Files.createDirectories(projectRootPath);
            } else if (!Files.isDirectory(projectRootPath)) {
                throw new IOException("Project root path is not a directory: " + projectRoot);
            }
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(frame, "Invalid project root directory: " + ex.getMessage(),
                "Error", JOptionPane.ERROR_MESSAGE);
            LOGGER.log(Level.SEVERE, "Project root error", ex);
            return;
        }

        try {
            DatabaseMetaData metaData = connection.getMetaData();
            
            ResultSet columns = metaData.getColumns(null, null, tableName, null);
            List<ColumnInfo> columnsInfo = new ArrayList<>();
            while (columns.next()) {
                columnsInfo.add(new ColumnInfo(
                    columns.getString("COLUMN_NAME"),
                    columns.getInt("DATA_TYPE"),
                    columns.getString("TYPE_NAME"),
                    columns.getString("REMARKS"),
                    columns.getInt("COLUMN_SIZE"),
                    columns.getInt("NULLABLE"),
                    columns.getInt("DECIMAL_DIGITS"),
                    tableName
                ));
            }
            
            String primaryKey = null;
            ResultSet primaryKeys = metaData.getPrimaryKeys(null, null, tableName);
            if (primaryKeys.next()) {
                primaryKey = primaryKeys.getString("COLUMN_NAME");
            }
            
            String className = toCamelCase(tableName, true);
            
            generateApplicationClass(projectRoot, basePackage, tableName);
            generateModelClass(projectRoot, basePackage, className, columnsInfo, primaryKey);
            generateRepository(projectRoot, basePackage, className);
            generateService(projectRoot, basePackage, className, paginationCheck.isSelected());
            generateController(projectRoot, basePackage, className, columnsInfo, primaryKey, 
                             paginationCheck.isSelected(), validationCheck.isSelected());
            generateTemplates(projectRoot, className, columnsInfo, primaryKey, 
                            paginationCheck.isSelected(), validationCheck.isSelected());
            generateLayoutTemplate(projectRoot, className);
            generateHomeController(projectRoot, basePackage);
            generateHomeTemplate(projectRoot);
            generatePropertiesFile(projectRoot, dbTypeCombo.getSelectedItem().toString(), dbName, username, password);
            generatePomFile(projectRoot);
            generateMenuConfig(projectRoot, basePackage, className);
            
            JOptionPane.showMessageDialog(frame, 
                "Full scaffolding generated successfully for table: " + tableName + " at " + projectRoot,
                "Success", JOptionPane.INFORMATION_MESSAGE);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(frame, 
                "Error generating scaffold: " + ex.getMessage(),
                "Error", JOptionPane.ERROR_MESSAGE);
            LOGGER.log(Level.SEVERE, "Scaffold generation error", ex);
        }
    }

    private void generateApplicationClass(String projectRoot, String basePackage, String tableName) throws IOException {
        String appName = toCamelCase(tableName, true) + "Application";
        String content = """
            package %s;
            
            import org.springframework.boot.SpringApplication;
            import org.springframework.boot.autoconfigure.SpringBootApplication;
            
            @SpringBootApplication
            public class %s {
                public static void main(String[] args) {
                    SpringApplication.run(%s.class, args);
                }
            }
            """.formatted(basePackage, appName, appName);
        
        Path path = Paths.get(projectRoot, "src/main/java", basePackage.replace(".", "/"), appName + ".java");
        Files.createDirectories(path.getParent());
        Files.write(path, content.getBytes());
        LOGGER.info("Generated Application class at: " + path);
    }

    private void generateModelClass(String projectRoot, String basePackage, String className, List<ColumnInfo> columnsInfo, String primaryKey) throws IOException {
        StringBuilder modelCode = new StringBuilder();
        modelCode.append("package ").append(basePackage).append(".model;\n\n");
        modelCode.append("import jakarta.persistence.*;\n");
        modelCode.append("import jakarta.validation.constraints.*;\n");
        modelCode.append("import lombok.*;\n");
        modelCode.append("import java.time.LocalDate;\n");
        modelCode.append("import java.time.format.DateTimeFormatter;\n");
        modelCode.append("import java.math.BigDecimal;\n");
        modelCode.append("\n");
        modelCode.append("@Entity\n");
        modelCode.append("@Table(name = \"").append(columnsInfo.get(0).tableName).append("\")\n");
        modelCode.append("@Getter\n@Setter\n@NoArgsConstructor\n@AllArgsConstructor\n@ToString\n");
        modelCode.append("public class ").append(className).append(" {\n");
        
        for (ColumnInfo column : columnsInfo) {
            String javaType = getJavaType(column.dataType, column.typeName);
            String fieldName = toCamelCase(column.name, false);
            String validationAnnotations = validationCheck.isSelected() ? getValidationAnnotations(column, javaType) : "";
            
            modelCode.append("    @Column(name = \"").append(column.name).append("\"");
            if (column.nullable == DatabaseMetaData.columnNoNulls) {
                modelCode.append(", nullable = false");
            }
            if (column.columnSize > 0 && javaType.equals("String")) {
                modelCode.append(", length = ").append(column.columnSize);
            }
            if (column.columnSize > 0 && column.decimalDigits > 0 && javaType.equals("BigDecimal")) {
                modelCode.append(", precision = ").append(column.columnSize).append(", scale = ").append(column.decimalDigits);
            }
            modelCode.append(")\n");
            if (column.name.equals(primaryKey)) {
                modelCode.append("    @Id\n    @GeneratedValue(strategy = GenerationType.IDENTITY)\n");
            }
            modelCode.append(validationAnnotations);
            modelCode.append("    private ").append(javaType).append(" ").append(fieldName).append(";\n\n");
        }
        
        for (ColumnInfo column : columnsInfo) {
            if (getJavaType(column.dataType, column.typeName).equals("LocalDate")) {
                String fieldName = toCamelCase(column.name, false);
                modelCode.append("    public String getFormatted").append(capitalize(fieldName)).append("() {\n");
                modelCode.append("        if (this.").append(fieldName).append(" != null) {\n");
                modelCode.append("            return this.").append(fieldName).append(".format(DateTimeFormatter.ofPattern(\"dd-MM-yyyy\"));\n");
                modelCode.append("        }\n");
                modelCode.append("        return \"\";\n");
                modelCode.append("    }\n\n");
            }
        }
        
        modelCode.append("}");
        
        Path path = Paths.get(projectRoot, "src/main/java", basePackage.replace(".", "/"), "model", className + ".java");
        Files.createDirectories(path.getParent());
        Files.write(path, modelCode.toString().getBytes());
        LOGGER.info("Generated Model class at: " + path);
    }

    private void generateRepository(String projectRoot, String basePackage, String className) throws IOException {
        String content = """
            package %s.repository;
            
            import %s.model.%s;
            import org.springframework.data.jpa.repository.JpaRepository;
            import org.springframework.stereotype.Repository;
            
            @Repository
            public interface %sRepository extends JpaRepository<%s, Integer> {
            }
            """.formatted(basePackage, basePackage, className, className, className);
        
        Path path = Paths.get(projectRoot, "src/main/java", basePackage.replace(".", "/"), "repository", className + "Repository.java");
        Files.createDirectories(path.getParent());
        Files.write(path, content.getBytes());
        LOGGER.info("Generated Repository at: " + path);
    }

    private void generateService(String projectRoot, String basePackage, String className, boolean includePagination) throws IOException {
        String paginationCode = includePagination ? """
            public Page<%s> getPaginated%s(int page, int size) {
                Pageable pageable = PageRequest.of(page, size);
                return %sRepository.findAll(pageable);
            }
            """.formatted(className, capitalize(className) + "s", lowerFirst(className)) : "";
        
        String content = """
            package %s.service;
            
            import %s.model.%s;
            import %s.repository.%sRepository;
            import org.springframework.beans.factory.annotation.Autowired;
            import org.springframework.stereotype.Service;
            %s
            import java.util.List;
            
            @Service
            public class %sService {
                private final %sRepository %sRepository;
                
                @Autowired
                public %sService(%sRepository %sRepository) {
                    this.%sRepository = %sRepository;
                }
                
                public List<%s> findAll() {
                    return %sRepository.findAll();
                }
                
                public %s findById(Integer id) {
                    return %sRepository.findById(id).orElse(null);
                }
                
                public %s save(%s %s) {
                    return %sRepository.save(%s);
                }
                
                public void deleteById(Integer id) {
                    %sRepository.deleteById(id);
                }
                
                %s
            }
            """.formatted(
                basePackage, basePackage, className, basePackage, className,
                includePagination ? "import org.springframework.data.domain.Page;\nimport org.springframework.data.domain.Pageable;\nimport org.springframework.data.domain.PageRequest;\n" : "",
                className, className, lowerFirst(className),
                className, className, lowerFirst(className), lowerFirst(className), lowerFirst(className),
                className, lowerFirst(className),
                className, lowerFirst(className),
                className, className, lowerFirst(className), lowerFirst(className), lowerFirst(className),
                lowerFirst(className),
                paginationCode
            );
        
        Path path = Paths.get(projectRoot, "src/main/java", basePackage.replace(".", "/"), "service", className + "Service.java");
        Files.createDirectories(path.getParent());
        Files.write(path, content.getBytes());
        LOGGER.info("Generated Service at: " + path);
    }

    private void generateController(String projectRoot, String basePackage, String className, List<ColumnInfo> columnsInfo, String primaryKey, boolean includePagination, boolean includeValidation) throws IOException {
    String modelName = lowerFirst(className);
    String validationImports = includeValidation ? "import jakarta.validation.Valid;\n" : "";
    String validationParameters = includeValidation ? "@Valid @ModelAttribute(\"" + modelName + "\") " + className + " " + modelName + "," : className + " " + modelName + ",";
    String validationCheck = includeValidation ? "BindingResult result,\n" : "";
    String validationErrorCheck = includeValidation ? """
                if (result.hasErrors()) {
                    model.addAttribute("error", result.getAllErrors().stream()
                        .map(ObjectError::getDefaultMessage)
                        .collect(Collectors.joining(", ")));
                    model.addAttribute("currentUri", request.getRequestURI());
                    return "%s/" + (action.equals("create") ? "create" : "edit") + "\";
                }
                """.formatted(modelName) : "";
    
    String paginationImports = includePagination ? "import org.springframework.data.domain.Page;\n" : "";
    String paginationMethod = includePagination ? """
            @GetMapping("/index")
            public String index(HttpServletRequest request, 
                              @RequestParam(defaultValue = "0") int page,
                              @RequestParam(defaultValue = "10") int size,
                              Model model) {
                Page<%s> %sPage = %sService.getPaginated%s(page, size);
                model.addAttribute("currentUri", request.getRequestURI());
                model.addAttribute("%ss", %sPage.getContent());
                model.addAttribute("currentPage", page);
                model.addAttribute("totalPages", %sPage.getTotalPages());
                model.addAttribute("totalItems", %sPage.getTotalElements());
                return "%s/index";
            }
            """.formatted(className, modelName, lowerFirst(className), capitalize(className) + "s", 
                         modelName + "s", modelName, modelName, modelName, modelName) : """
            @GetMapping("/index")
            public String index(HttpServletRequest request, Model model) {
                model.addAttribute("currentUri", request.getRequestURI());
                model.addAttribute("%ss", %sService.findAll());
                return "%s/index";
            }
            """.formatted(modelName + "s", lowerFirst(className), modelName);

    StringBuilder content = new StringBuilder();
    content.append("package ").append(basePackage).append(".controller;\n\n");
    content.append("import ").append(basePackage).append(".model.").append(className).append(";\n");
    content.append("import ").append(basePackage).append(".service.").append(className).append("Service;\n");
    content.append("import org.springframework.stereotype.Controller;\n");
    content.append("import org.springframework.ui.Model;\n");
    content.append("import jakarta.servlet.http.HttpServletRequest;\n");
    content.append("import org.springframework.web.bind.annotation.*;\n");
    if (includePagination) {
        content.append("import org.springframework.data.domain.Page;\n");
    }
    if (includeValidation) {
        content.append("import jakarta.validation.Valid;\n");
    }
    content.append("import java.util.stream.Collectors;\n\n");
    content.append("@Controller\n");
    content.append("@RequestMapping(\"/").append(modelName).append("\")\n");
    content.append("public class ").append(className).append("Controller {\n");
    content.append("    private final ").append(className).append("Service ").append(lowerFirst(className)).append("Service;\n\n");
    content.append("    @Autowired\n");
    content.append("    public ").append(className).append("Controller(").append(className).append("Service ").append(lowerFirst(className)).append("Service) {\n");
    content.append("        this.").append(lowerFirst(className)).append("Service = ").append(lowerFirst(className)).append("Service;\n");
    content.append("    }\n\n");
    content.append("    ").append(paginationMethod).append("\n\n");
    content.append("    @GetMapping(\"/create\")\n");
    content.append("    public String showCreateForm(HttpServletRequest request, Model model) {\n");
    content.append("        model.addAttribute(\"currentUri\", request.getRequestURI());\n");
    content.append("        model.addAttribute(\"").append(modelName).append("\", new ").append(className).append("());\n");
    content.append("        return \"").append(modelName).append("/create\";\n");
    content.append("    }\n\n");
    content.append("    @PostMapping(\"/create\")\n");
    content.append("    public String create").append(capitalize(className)).append("(").append(validationParameters).append("\n");
    content.append("                      ").append(validationCheck);
    content.append("                      HttpServletRequest request,\n");
    content.append("                      Model model) {\n");
    content.append("        ").append(validationErrorCheck).append("\n");
    content.append("        try {\n");
    content.append("            ").append(lowerFirst(className)).append("Service.save(").append(modelName).append(");\n");
    content.append("            return \"redirect:/").append(modelName).append("/index\";\n");
    content.append("        } catch (Exception e) {\n");
    content.append("            model.addAttribute(\"error\", \"Failed to create ").append(className).append(": \" + e.getMessage());\n");
    content.append("            model.addAttribute(\"currentUri\", request.getRequestURI());\n");
    content.append("            return \"").append(modelName).append("/create\";\n");
    content.append("        }\n");
    content.append("    }\n\n");
    // Similar append-based logic for edit, details, delete actions
    // ... (truncated for brevity)
    content.append("}");

    Path path = Paths.get(projectRoot, "src/main/java", basePackage.replace(".", "/"), "controller", className + "Controller.java");
    Files.createDirectories(path.getParent());
    Files.write(path, content.toString().getBytes());
    LOGGER.info("Generated Controller at: " + path);
}

    private void generateTemplates(String projectRoot, String className, List<ColumnInfo> columnsInfo, String primaryKey, boolean includePagination, boolean includeValidation) throws IOException {
        String modelName = lowerFirst(className);
        
        String indexContent = """
            <!DOCTYPE html>
            <html xmlns:th="http://www.thymeleaf.org"
                  xmlns:layout="http://www.ultraq.net.nz/thymeleaf/layout"
                  layout:decorate="~{layout}">
            <head>
                <title>%s List</title>
            </head>
            <body>
                <div layout:fragment="content">
                    <div class="content-container">
                        <h1>%s List</h1>
                        <div th:if="${error}" class="alert alert-danger alert-dismissible fade show" role="alert">
                            <i class="bi bi-exclamation-triangle-fill me-2"></i>
                            <span th:text="${error}"></span>
                            <button type="button" class="btn-close" data-bs-dismiss="alert"></button>
                        </div>
                        <div class="mb-3">
                            <a th:href="@{/%s/create}" class="btn btn-primary">
                                <i class="bi bi-person-plus-fill me-2"></i>Add %s
                            </a>
                        </div>
                        <div class="table-responsive">
                            <table class="table table-striped table-bordered">
                                <thead>
                                    <tr>
                                        %s
                                        <th>Actions</th>
                                    </tr>
                                </thead>
                                <tbody>
                                    <tr th:each="%s, iterStat : ${%ss}">
                                        %s
                                        <td>
                                            <a th:href="@{/%s/details/{id}(id=${%s.id})}" 
                                               class="btn btn-sm btn-info">
                                                <i class="bi bi-eye-fill me-1"></i>View
                                            </a>
                                            <a th:href="@{/%s/edit/{id}(id=${%s.id})}" 
                                               class="btn btn-sm btn-primary">
                                                <i class="bi bi-pencil-fill me-1"></i>Edit
                                            </a>
                                            <a th:href="@{/%s/delete/{id}(id=${%s.id})}" 
                                               class="btn btn-sm btn-danger">
                                                <i class="bi bi-trash-fill me-1"></i>Delete
                                            </a>
                                        </td>
                                    </tr>
                                    <tr th:if="${%ss.isEmpty()}">
                                        <td colspan="%d" class="text-center">No %ss found</td>
                                    </tr>
                                </tbody>
                            </table>
                        </div>
                        %s
                    </div>
                </div>
            </body>
            </html>
            """.formatted(
                className, className,
                modelName, className,
                columnsInfo.stream().map(c -> "<th>" + capitalize(toCamelCase(c.name, false)) + "</th>").collect(Collectors.joining("\n                                        ")),
                modelName, modelName + "s",
                columnsInfo.stream().map(c -> {
                    String fieldName = toCamelCase(c.name, false);
                    String javaType = getJavaType(c.dataType, c.typeName);
                    return "<td th:text=\"" + (javaType.equals("BigDecimal") ? "${#numbers.formatCurrency(" + modelName + "." + fieldName + ")}" :
                             javaType.equals("LocalDate") ? "${" + modelName + ".getFormatted" + capitalize(fieldName) + "()}" : 
                             "${" + modelName + "." + fieldName + "}") + "\"></td>";
                }).collect(Collectors.joining("\n                                        ")),
                modelName, modelName, modelName, modelName, modelName, modelName,
                modelName + "s", columnsInfo.size() + 1, modelName + "s",
                includePagination ? """
                        <nav th:if="${totalPages > 1}" aria-label="Page navigation">
                            <ul class="pagination justify-content-center">
                                <li th:class="${currentPage == 0} ? 'page-item disabled' : 'page-item'">
                                    <a class="page-link" th:href="@{/%s/index(page=${currentPage - 1},size=${size})}">Previous</a>
                                </li>
                                <li th:each="page : ${#numbers.sequence(0, totalPages - 1)}"
                                    th:class="${page == currentPage} ? 'page-item active' : 'page-item'">
                                    <a class="page-link" th:href="@{/%s/index(page=${page},size=${size})}" th:text="${page + 1}"></a>
                                </li>
                                <li th:class="${currentPage == totalPages - 1} ? 'page-item disabled' : 'page-item'">
                                    <a class="page-link" th:href="@{/%s/index(page=${currentPage + 1},size=${size})}">Next</a>
                                </li>
                            </ul>
                        </nav>
                        """ .formatted(modelName, modelName, modelName) : ""
            );
        
        Path indexPath = Paths.get(projectRoot, "src/main/resources/templates", modelName, "index.html");
        Files.createDirectories(indexPath.getParent());
        Files.write(indexPath, indexContent.getBytes());
        LOGGER.info("Generated index template at: " + indexPath);

        String createContent = """
            <!DOCTYPE html>
            <html xmlns:th="http://www.thymeleaf.org"
                  xmlns:layout="http://www.ultraq.net.nz/thymeleaf/layout"
                  layout:decorate="~{layout}">
            <head>
                <title>Create %s</title>
            </head>
            <body>
                <div layout:fragment="content">
                    <div class="content-container">
                        <h1>Create %s</h1>
                        <div th:if="${error}" class="alert alert-danger alert-dismissible fade show" role="alert">
                            <i class="bi bi-exclamation-triangle-fill me-2"></i>
                            <span th:text="${error}"></span>
                            <button type="button" class="btn-close" data-bs-dismiss="alert"></button>
                        </div>
                        <form th:action="@{/%s/create}" th:object="${%s}" method="post" class="needs-validation" novalidate>
                            %s
                            <div class="mt-3">
                                <button type="submit" class="btn btn-primary">
                                    <i class="bi bi-save-fill me-2"></i>Save
                                </button>
                                <a th:href="@{/%s/index}" class="btn btn-secondary">
                                    <i class="bi bi-arrow-left me-2"></i>Back to List
                                </a>
                            </div>
                        </form>
                    </div>
                </div>
            </body>
            </html>
            """.formatted(
                className, className, modelName, modelName,
                columnsInfo.stream()
                    .filter(c -> !c.name.equals(primaryKey))
                    .map(c -> {
                        String fieldName = toCamelCase(c.name, false);
                        String inputType = getHtmlInputType(getJavaType(c.dataType, c.typeName));
                        return """
                            <div class="mb-3">
                                <label for="%s" class="form-label">%s</label>
                                <input type="%s" class="form-control" id="%s" 
                                       th:field="*{%s}" th:classappend="${#fields.hasErrors('%s')} ? 'is-invalid'"
                                       placeholder="Enter %s" required>
                                <div th:if="${#fields.hasErrors('%s')}" 
                                     th:errors="*{%s}" class="invalid-feedback"></div>
                            </div>
                            """.formatted(fieldName, capitalize(fieldName), inputType, fieldName, 
                                         fieldName, fieldName, fieldName, fieldName, fieldName);
                    }).collect(Collectors.joining("\n")),
                modelName
            );
        
        Path createPath = Paths.get(projectRoot, "src/main/resources/templates", modelName, "create.html");
        Files.createDirectories(createPath.getParent());
        Files.write(createPath, createContent.getBytes());
        LOGGER.info("Generated create template at: " + createPath);

        String editContent = createContent.replace("Create " + className, "Edit " + className)
                                         .replace("th:action=\"@{/" + modelName + "/create}\"", 
                                                 "th:action=\"@{/" + modelName + "/edit/{id}(id=${" + modelName + ".id})}\"");
        Path editPath = Paths.get(projectRoot, "src/main/resources/templates", modelName, "edit.html");
        Files.createDirectories(editPath.getParent());
        Files.write(editPath, editContent.getBytes());
        LOGGER.info("Generated edit template at: " + editPath);

        String detailsContent = """
            <!DOCTYPE html>
            <html xmlns:th="http://www.thymeleaf.org"
                  xmlns:layout="http://www.ultraq.net.nz/thymeleaf/layout"
                  layout:decorate="~{layout}">
            <head>
                <title>%s Details</title>
            </head>
            <body>
                <div layout:fragment="content">
                    <div class="content-container">
                        <h1>%s Details</h1>
                        <div th:if="${error}" class="alert alert-danger alert-dismissible fade show" role="alert">
                            <i class="bi bi-exclamation-triangle-fill me-2"></i>
                            <span th:text="${error}"></span>
                            <button type="button" class="btn-close" data-bs-dismiss="alert"></button>
                        </div>
                        <div class="card">
                            <div class="card-body">
                                %s
                            </div>
                        </div>
                        <div class="mt-3">
                            <a th:href="@{/%s/edit/{id}(id=${%s.id})}" class="btn btn-primary">
                                <i class="bi bi-pencil-fill me-2"></i>Edit
                            </a>
                            <a th:href="@{/%s/delete/{id}(id=${%s.id})}" class="btn btn-danger">
                                <i class="bi bi-trash-fill me-2"></i>Delete
                            </a>
                            <a th:href="@{/%s/index}" class="btn btn-secondary">
                                <i class="bi bi-arrow-left me-2"></i>Back to List
                            </a>
                        </div>
                    </div>
                </div>
            </body>
            </html>
            """.formatted(
                className, className,
                columnsInfo.stream().map(c -> {
                    String fieldName = toCamelCase(c.name, false);
                    String javaType = getJavaType(c.dataType, c.typeName);
                    return "<p><strong>" + capitalize(fieldName) + ":</strong> <span th:text=\"" + 
                           (javaType.equals("BigDecimal") ? "${#numbers.formatCurrency(" + modelName + "." + fieldName + ")}" :
                            javaType.equals("LocalDate") ? "${" + modelName + ".getFormatted" + capitalize(fieldName) + "()}" : 
                            "${" + modelName + "." + fieldName + "}") + "\"></span></p>";
                }).collect(Collectors.joining("\n                                ")),
                modelName, modelName, modelName, modelName, modelName
            );
        
        Path detailsPath = Paths.get(projectRoot, "src/main/resources/templates", modelName, "details.html");
        Files.createDirectories(detailsPath.getParent());
        Files.write(detailsPath, detailsContent.getBytes());
        LOGGER.info("Generated details template at: " + detailsPath);

        String deleteContent = """
            <!DOCTYPE html>
            <html xmlns:th="http://www.thymeleaf.org"
                  xmlns:layout="http://www.ultraq.net.nz/thymeleaf/layout"
                  layout:decorate="~{layout}">
            <head>
                <title>Delete %s</title>
            </head>
            <body>
                <div layout:fragment="content">
                    <div class="content-container">
                        <h1>Delete %s</h1>
                        <div th:if="${error}" class="alert alert-danger alert-dismissible fade show" role="alert">
                            <i class="bi bi-exclamation-triangle-fill me-2"></i>
                            <span th:text="${error}"></span>
                            <button type="button" class="btn-close" data-bs-dismiss="alert"></button>
                        </div>
                        <p>Are you sure you want to delete this %s?</p>
                        <div class="card">
                            <div class="card-body">
                                %s
                            </div>
                        </div>
                        <form th:action="@{/%s/delete/{id}(id=${%s.id})}" method="post">
                            <div class="mt-3">
                                <button type="submit" class="btn btn-danger">
                                    <i class="bi bi-trash-fill me-2"></i>Confirm Delete
                                </button>
                                <a th:href="@{/%s/index}" class="btn btn-secondary">
                                    <i class="bi bi-arrow-left me-2"></i>Cancel
                                </a>
                            </div>
                        </form>
                    </div>
                </div>
            </body>
            </html>
            """.formatted(
                className, className, className,
                columnsInfo.stream().map(c -> {
                    String fieldName = toCamelCase(c.name, false);
                    String javaType = getJavaType(c.dataType, c.typeName);
                    return "<p><strong>" + capitalize(fieldName) + ":</strong> <span th:text=\"" + 
                           (javaType.equals("BigDecimal") ? "${#numbers.formatCurrency(" + modelName + "." + fieldName + ")}" :
                            javaType.equals("LocalDate") ? "${" + modelName + ".getFormatted" + capitalize(fieldName) + "()}" : 
                            "${" + modelName + "." + fieldName + "}") + "\"></span></p>";
                }).collect(Collectors.joining("\n                                ")),
                modelName, modelName, modelName
            );
        
        Path deletePath = Paths.get(projectRoot, "src/main/resources/templates", modelName, "delete.html");
        Files.createDirectories(deletePath.getParent());
        Files.write(deletePath, deleteContent.getBytes());
        LOGGER.info("Generated delete template at: " + deletePath);
    }

 private void generateLayoutTemplate(String projectRoot, String className) throws IOException {
    String modelName = lowerFirst(className);
    String content = """
       String content = \"""
                    <!DOCTYPE html>
                    <html xmlns:th="http://www.thymeleaf.org"
                          xmlns:layout="http://www.ultraq.net.nz/thymeleaf/layout">
                    <head>
                        <meta charset="UTF-8">
                        <meta name="viewport" content="width=device-width, initial-scale=1">
                        <title layout:title-pattern="$CONTENT_TITLE - %s Management System">%s Management System</title>
                        <link href="https://cdn.jsdelivr.net/npm/bootstrap@5.3.0/dist/css/bootstrap.min.css" rel="stylesheet">
                        <link rel="stylesheet" href="https://cdn.jsdelivr.net/npm/bootstrap-icons@1.10.0/font/bootstrap-icons.css">
                        <style>
                            :root {
                                --bs-body-bg: #f8f9fa;
                                --bs-body-color: #212529;
                                --navbar-bg: #343a40;
                                --navbar-color: rgba(255, 255, 255, 0.85);
                                --navbar-active-bg: #495057;
                                --dropdown-bg: #343a40;
                                --dropdown-color: rgba(255, 255, 255, 0.85);
                                --validation-error: #dc3545;
                                --content-bg: #ffffff;
                            }
                            [data-bs-theme="dark"] {
                                --bs-body-bg: #212529;
                                --bs-body-color: #f8f9fa;
                                --navbar-bg: #1a1a1a;
                                --navbar-color: rgba(255, 255, 255, 0.85);
                                --navbar-active-bg: #2c3034;
                                --dropdown-bg: #2c3034;
                                --dropdown-color: rgba(255, 255, 255, 0.85);
                                --validation-error: #ff6b6b;
                                --content-bg: #2c3034;
                            }
                            body {
                                background-color: var(--bs-body-bg);
                                color: var(--bs-body-color);
                                padding-top: 56px;
                                min-height: 100vh;
                            }
                            .navbar-custom {
                                background-color: var(--navbar-bg) !important;
                                color: var(--navbar-color);
                                box-shadow: 0 2px 4px rgba(0, 0, 0, 0.1);
                            }
                            .navbar-custom .navbar-brand,
                            .navbar-custom .nav-link {
                                color: var(--navbar-color);
                            }
                            .navbar-custom .nav-link:hover,
                            .navbar-custom .nav-link:focus,
                            .navbar-custom .nav-link.active {
                                background-color: var(--navbar-active-bg);
                                color: white;
                            }
                            .content-container {
                                padding: 2rem;
                                background-color: var(--content-bg);
                                border-radius: 0.5rem;
                                box-shadow: 0 0.125rem 0.25rem rgba(0, 0, 0, 0.075);
                                margin-top: 1rem;
                            }
                            .card {
                                background-color: var(--content-bg);
                                border-color: rgba(0, 0, 0, 0.125);
                            }
                            .validation-summary-errors,
                            .field-validation-error {
                                color: var(--validation-error);
                            }
                            .input-validation-error {
                                border-color: var(--validation-error) !important;
                            }
                            .table {
                                background-color: var(--content-bg);
                            }
                            .table th {
                                background-color: var(--navbar-bg);
                                color: var(--navbar-color);
                            }
                            .form-control, .form-select {
                                background-color: var(--content-bg);
                                color: var(--bs-body-color);
                                border-color: #ced4da;
                            }
                            .footer {
                                background-color: var(--navbar-bg);
                                color: var(--navbar-color);
                                padding: 1rem 0;
                                margin-top: 2rem;
                            }
                        </style>
                        <script>
                            document.addEventListener('DOMContentLoaded', function() {
                                const switchInput = document.getElementById('darkModeSwitch');
                                const themeIcon = document.getElementById('themeIcon');
                                const themeText = document.getElementById('themeText');
                                const currentTheme = localStorage.getItem('bsTheme') || 'light';
                                
                                document.documentElement.setAttribute('data-bs-theme', currentTheme);
                                updateThemeSwitch(currentTheme);
                                
                                switchInput.addEventListener('change', function() {
                                    const newTheme = switchInput.checked ? 'dark' : 'light';
                                    document.documentElement.setAttribute('data-bs-theme', newTheme);
                                    localStorage.setItem('bsTheme', newTheme);
                                    updateThemeSwitch(newTheme);
                                });
                                
                                function updateThemeSwitch(theme) {
                                    switchInput.checked = theme === 'dark';
                                    themeIcon.className = 'bi ' + (theme === 'dark' ? 'bi-moon-stars-fill' : 'bi-sun-fill');
                                    themeText.textContent = theme === 'dark' ? 'Dark Mode' : 'Light Mode';
                                }
                            });
                        </script>
                    </head>
                    <body>
                        <nav class="navbar navbar-expand-md navbar-custom fixed-top">
                            <div class="container">
                                <a class="navbar-brand" th:href="@{/%s/index}">
                                    <i class="bi bi-people-fill me-2"></i>%s Management
                                </a>
                                <button class="navbar-toggler" type="button" data-bs-toggle="collapse" data-bs-target="#mainNavbar">
                                    <span class="navbar-toggler-icon"></span>
                                </button>
                                <div class="collapse navbar-collapse" id="mainNavbar">
                                    <ul class="navbar-nav me-auto">
                                        <li th:each="menu : ${@menuConfig.getMenus()}" class="nav-item">
                                            <a class="nav-link" th:href="${menu.url}"
                                               th:classappend="${#strings.contains(currentUri, menu.url)} ? 'active'">
                                                <i class="bi bi-house-door me-1"></i>
                                                <span th:text="${menu.name}"></span>
                                            </a>
                                        </li>
                                        <li class="nav-item">
                                            <a class="nav-link" th:href="@{/%s/create}"
                                               th:classappend="${#strings.contains(currentUri, '/%s/create')} ? 'active'">
                                                <i class="bi bi-person-plus me-1"></i>Add %s
                                            </a>
                                        </li>
                                    </ul>
                                    <div class="d-flex">
                                        <div class="form-check form-switch">
                                            <input class="form-check-input" type="checkbox" id="darkModeSwitch">
                                            <label class="form-check-label" for="darkModeSwitch">
                                                <i class="bi" id="themeIcon"></i>
                                                <span id="themeText">Dark Mode</span>
                                            </label>
                                        </div>
                                    </div>
                                </div>
                            </div>
                        </nav>
                        <main class="container my-4">
                            <div layout:fragment="content"></div>
                        </main>
                        <footer class="footer text-center">
                            <div class="container">
                                <span>&copy; 2025 %s Management System</span>
                            </div>
                        </footer>
                        <script src="https://cdn.jsdelivr.net/npm/bootstrap@5.3.0/dist/js/bootstrap.bundle.min.js"></script>
                        <script>
                            (function() {
                                'use strict';
                                var forms = document.querySelectorAll('.needs-validation');
                                Array.prototype.slice.call(forms).forEach(function(form) {
                                    form.addEventListener('submit', function(event) {
                                        if (!form.checkValidity()) {
                                            event.preventDefault();
                                            event.stopPropagation();
                                        }
                                        form.classList.add('was-validated');
                                    }, false);
                                });
                            })();
                        </script>
                    </body>
                    </html>
                     
                     
                     
        """.formatted(
        className,   // Title pattern
        className,   // Title content
        modelName,   // Navbar brand href
        className,   // Navbar brand text
        modelName,   // Create link href
        modelName,   // Create link condition
        className,   // Create link text
        className    // Footer text
    );
    
    Path path = Paths.get(projectRoot, "src/main/resources/templates", "layout.html");
    Files.createDirectories(path.getParent());
    Files.write(path, content.getBytes());
    LOGGER.info("Generated layout template at: " + path);
}

    private void generateHomeController(String projectRoot, String basePackage) throws IOException {
        String content = """
            package %s.controller;
            
            import jakarta.servlet.http.HttpServletRequest;
            import org.springframework.stereotype.Controller;
            import org.springframework.ui.Model;
            import org.springframework.web.bind.annotation.GetMapping;
            
            @Controller
            public class HomeController {
                @GetMapping("/")
                public String homePage(Model model, HttpServletRequest request) {
                    model.addAttribute("currentUri", request.getRequestURI());
                    return "homefolder/index";
                }
            }
            """.formatted(basePackage);
        
        Path path = Paths.get(projectRoot, "src/main/java", basePackage.replace(".", "/"), "controller", "HomeController.java");
        Files.createDirectories(path.getParent());
        Files.write(path, content.getBytes());
        LOGGER.info("Generated HomeController at: " + path);
    }

    private void generateHomeTemplate(String projectRoot) throws IOException {
        String content = """
            <!DOCTYPE html>
            <html xmlns:th="http://www.thymeleaf.org"
                  xmlns:layout="http://www.ultraq.net.nz/thymeleaf/layout"
                  layout:decorate="~{layout}">
            <head>
                <title>Welcome</title>
            </head>
            <body>
                <div layout:fragment="content">
                    <div class="container text-center mt-5">
                        <h1>Welcome</h1>
                        <p>This is the home page.</p>
                    </div>
                </div>
            </body>
            </html>
            """;
        
        Path path = Paths.get(projectRoot, "src/main/resources/templates/homefolder/index.html");
        Files.createDirectories(path.getParent());
        Files.write(path, content.getBytes());
        LOGGER.info("Generated home template at: " + path);
    }

    private void generatePropertiesFile(String projectRoot, String dbType, String dbName, String username, String password) throws IOException {
        String datasourceConfig = dbType.equals("MySQL") ? """
            spring.datasource.url=jdbc:mysql://localhost:3306/%s?useSSL=false&serverTimezone=UTC
            spring.datasource.username=%s
            spring.datasource.password=%s
            spring.datasource.driver-class-name=com.mysql.cj.jdbc.Driver
            """.formatted(dbName, username, password) : """
            spring.datasource.url=jdbc:sqlite:%s
            spring.datasource.driver-class-name=org.sqlite.JDBC
            """.formatted(dbName);
        
        String content = """
            spring.application.name=scaffold-app
            %s
            spring.jpa.hibernate.ddl-auto=update
            spring.jpa.show-sql=true
            spring.jpa.properties.hibernate.format_sql=true
            spring.jpa.generate-ddl=true
            spring.jpa.defer-datasource-initialization=true
            spring.thymeleaf.cache=false
            spring.thymeleaf.prefix=classpath:/templates/
            spring.thymeleaf.suffix=.html
            spring.thymeleaf.mode=HTML
            spring.thymeleaf.enabled=true
            server.port=8080
            server.error.include-message=always
            server.error.include-stacktrace=always
            spring.mvc.locale=hi_IN
            spring.mvc.locale-resolver=fixed
            """.formatted(datasourceConfig);
        
        Path path = Paths.get(projectRoot, "src/main/resources", "application.properties");
        Files.createDirectories(path.getParent());
        Files.write(path, content.getBytes());
        LOGGER.info("Generated application.properties at: " + path);
    }

    private void generatePomFile(String projectRoot) throws IOException {
        String content = """
            <?xml version="1.0" encoding="UTF-8"?>
            <project xmlns="http://maven.apache.org/POM/4.0.0"
                     xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
                     xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 https://maven.apache.org/xsd/maven-4.0.0.xsd">
                <modelVersion>4.0.0</modelVersion>
                <groupId>com.example</groupId>
                <artifactId>scaffold-app</artifactId>
                <version>0.0.1-SNAPSHOT</version>
                <name>scaffold-app</name>
                <description>Spring Boot Scaffold Application</description>
                
                <properties>
                    <java.version>17</java.version>
                    <spring-boot.version>3.5.4</spring-boot.version>
                </properties>
                
                <dependencies>
                    <dependency>
                        <groupId>org.springframework.boot</groupId>
                        <artifactId>spring-boot-starter-web</artifactId>
                    </dependency>
                    <dependency>
                        <groupId>org.springframework.boot</groupId>
                        <artifactId>spring-boot-starter-data-jpa</artifactId>
                    </dependency>
                    <dependency>
                        <groupId>org.springframework.boot</groupId>
                        <artifactId>spring-boot-starter-thymeleaf</artifactId>
                    </dependency>
                    <dependency>
                        <groupId>org.springframework.boot</groupId>
                        <artifactId>spring-boot-starter-validation</artifactId>
                    </dependency>
                    <dependency>
                        <groupId>nz.net.ultraq.thymeleaf</groupId>
                        <artifactId>thymeleaf-layout-dialect</artifactId>
                        <version>3.2.1</version>
                    </dependency>
                    <dependency>
                        <groupId>org.projectlombok</groupId>
                        <artifactId>lombok</artifactId>
                        <optional>true</optional>
                    </dependency>
                    <dependency>
                        <groupId>org.springframework.boot</groupId>
                        <artifactId>spring-boot-devtools</artifactId>
                        <scope>runtime</scope>
                        <optional>true</optional>
                    </dependency>
                    <dependency>
                        <groupId>com.mysql</groupId>
                        <artifactId>mysql-connector-j</artifactId>
                        <scope>runtime</scope>
                    </dependency>
                    <dependency>
                        <groupId>org.xerial</groupId>
                        <artifactId>sqlite-jdbc</artifactId>
                        <version>3.42.0</version>
                        <scope>runtime</scope>
                    </dependency>
                </dependencies>
                
                <build>
                    <plugins>
                        <plugin>
                            <groupId>org.springframework.boot</groupId>
                            <artifactId>spring-boot-maven-plugin</artifactId>
                            <configuration>
                                <mainClass>com.example.Application</mainClass>
                            </configuration>
                        </plugin>
                    </plugins>
                </build>
            </project>
            """;
        
        Path path = Paths.get(projectRoot, "pom.xml");
        Files.createDirectories(path.getParent());
        Files.write(path, content.getBytes());
        LOGGER.info("Generated pom.xml at: " + path);
    }

    private void generateMenuConfig(String projectRoot, String basePackage, String className) throws IOException {
        String content = """
            package %s.config;
            
            import org.springframework.context.annotation.Bean;
            import org.springframework.context.annotation.Configuration;
            import java.util.Arrays;
            import java.util.List;
            
            @Configuration
            public class MenuConfig {
                @Bean
                public List<MenuItem> getMenus() {
                    return Arrays.asList(
                        new MenuItem("Home", "/"),
                        new MenuItem("%s", "/%s/index")
                    );
                }
                
                public static class MenuItem {
                    private final String name;
                    private final String url;
                    
                    public MenuItem(String name, String url) {
                        this.name = name;
                        this.url = url;
                    }
                    
                    public String getName() { return name; }
                    public String getUrl() { return url; }
                }
            }
            """.formatted(basePackage, capitalize(lowerFirst(className)), lowerFirst(className));
        
        Path path = Paths.get(projectRoot, "src/main/java", basePackage.replace(".", "/"), "config", "MenuConfig.java");
        Files.createDirectories(path.getParent());
        Files.write(path, content.getBytes());
        LOGGER.info("Generated MenuConfig at: " + path);
    }

    private String toCamelCase(String input, boolean capitalizeFirst) {
        StringBuilder result = new StringBuilder();
        boolean nextUpper = capitalizeFirst;
        
        for (char c : input.toLowerCase().toCharArray()) {
            if (c == '_') {
                nextUpper = true;
            } else {
                if (nextUpper) {
                    result.append(Character.toUpperCase(c));
                    nextUpper = false;
                } else {
                    result.append(c);
                }
            }
        }
        return result.toString();
    }

    private String lowerFirst(String input) {
        if (input == null || input.isEmpty()) {
            return input;
        }
        return Character.toLowerCase(input.charAt(0)) + input.substring(1);
    }

    private String capitalize(String input) {
        if (input == null || input.isEmpty()) {
            return input;
        }
        return Character.toUpperCase(input.charAt(0)) + input.substring(1);
    }

    private String getJavaType(int sqlType, String typeName) {
        return switch (sqlType) {
            case Types.BIT, Types.BOOLEAN -> "Boolean";
            case Types.TINYINT -> "Byte";
            case Types.SMALLINT -> "Short";
            case Types.INTEGER -> "Integer";
            case Types.BIGINT -> "Long";
            case Types.FLOAT, Types.REAL -> "Float";
            case Types.DOUBLE -> "Double";
            case Types.NUMERIC, Types.DECIMAL -> "BigDecimal";
            case Types.CHAR, Types.VARCHAR, Types.LONGVARCHAR, Types.NCHAR, 
                 Types.NVARCHAR, Types.LONGNVARCHAR -> "String";
            case Types.DATE -> "LocalDate";
            case Types.TIME -> "LocalTime";
            case Types.TIMESTAMP -> "LocalDateTime";
            case Types.BINARY, Types.VARBINARY, Types.LONGVARBINARY -> "byte[]";
            case Types.BLOB -> "Blob";
            case Types.CLOB -> "Clob";
            default -> "Object";
        };
    }

    private String getHtmlInputType(String javaType) {
        return switch (javaType) {
            case "LocalDate" -> "date";
            case "LocalTime" -> "time";
            case "LocalDateTime" -> "datetime-local";
            case "Integer", "Long", "Short", "Byte", "BigDecimal" -> "number";
            case "Boolean" -> "checkbox";
            case "String" -> "text";
            default -> "text";
        };
    }

    private String getValidationAnnotations(ColumnInfo column, String javaType) {
        StringBuilder annotations = new StringBuilder();
        
        if (column.nullable == DatabaseMetaData.columnNoNulls) {
            annotations.append("    @NotNull(message = \"").append(capitalize(toCamelCase(column.name, false)))
                       .append(" is required\")\n");
            if (javaType.equals("String")) {
                annotations.append("    @NotBlank(message = \"").append(capitalize(toCamelCase(column.name, false)))
                           .append(" is required\")\n");
            }
        }
        
        switch (javaType) {
            case "String":
                if (column.columnSize > 0) {
                    annotations.append("    @Size(min=2, max=").append(column.columnSize)
                               .append(", message=\"").append(capitalize(toCamelCase(column.name, false)))
                               .append(" must be between 2 and ").append(column.columnSize).append(" characters\")\n");
                }
                if (column.name.toLowerCase().contains("mobile") || column.name.toLowerCase().contains("phone")) {
                    annotations.append("    @Pattern(regexp=\"^[0-9]{10}$\", message=\"Mobile number must be exactly 10 digits\")\n");
                } else if (column.name.toLowerCase().contains("name")) {
                    annotations.append("    @Pattern(regexp=\"^[a-zA-Z ]+$\", message=\"Name must contain only letters and spaces\")\n");
                } else if (column.name.toLowerCase().contains("email")) {
                    annotations.append("    @Email(message=\"Must be a valid email address\")\n");
                }
                break;
            case "BigDecimal":
                if (column.columnSize > 0 && column.decimalDigits > 0) {
                    annotations.append("    @Digits(integer=").append(column.columnSize - column.decimalDigits)
                               .append(", fraction=").append(column.decimalDigits)
                               .append(", message=\"").append(capitalize(toCamelCase(column.name, false)))
                               .append(" must be a number with up to ").append(column.columnSize - column.decimalDigits)
                               .append(" digits and ").append(column.decimalDigits).append(" decimal places\")\n");
                    annotations.append("    @DecimalMin(value=\"100.00\", message=\"").append(capitalize(toCamelCase(column.name, false)))
                               .append(" must be at least 100.00\")\n");
                    annotations.append("    @DecimalMax(value=\"99999.99\", message=\"").append(capitalize(toCamelCase(column.name, false)))
                               .append(" must be less than 100000.00\")\n");
                }
                break;
            case "LocalDate":
                annotations.append("    @PastOrPresent(message=\"").append(capitalize(toCamelCase(column.name, false)))
                           .append(" must be today or in the past\")\n");
                annotations.append("    @DateTimeFormat(pattern=\"yyyy-MM-dd\")\n");
                break;
        }
        
        return annotations.toString();
    }

    private static class ColumnInfo {
        String name;
        int dataType;
        String typeName;
        String remarks;
        int columnSize;
        int nullable;
        int decimalDigits;
        String tableName;

        public ColumnInfo(String name, int dataType, String typeName, String remarks, int columnSize, int nullable, int decimalDigits, String tableName) {
            this.name = name;
            this.dataType = dataType;
            this.typeName = typeName;
            this.remarks = remarks;
            this.columnSize = columnSize;
            this.nullable = nullable;
            this.decimalDigits = decimalDigits;
            this.tableName = tableName;
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception e) {
                LOGGER.log(Level.SEVERE, "Failed to set look and feel", e);
            }
            new DatabaseScaffoldGenerator();
        });
    }
}



