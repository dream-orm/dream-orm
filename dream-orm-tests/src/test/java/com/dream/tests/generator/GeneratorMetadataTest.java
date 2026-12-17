package com.dream.tests.generator;

import com.dream.generator.AbstractGeneratorHandler;
import com.dream.generator.Generator;
import org.h2.jdbcx.JdbcDataSource;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.Statement;
import java.sql.Types;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

class GeneratorMetadataTest {
    private JdbcDataSource dataSource;

    @BeforeEach
    void createDatabase() throws Exception {
        dataSource = new JdbcDataSource();
        dataSource.setURL("jdbc:h2:mem:generator_" + UUID.randomUUID().toString().replace("-", "")
                + ";DB_CLOSE_DELAY=-1");
        dataSource.setUser("sa");
        dataSource.setPassword("");
        try (Connection connection = dataSource.getConnection();
             Statement statement = connection.createStatement()) {
            statement.execute("create table sample_account ("
                    + "id bigint primary key,"
                    + "user_name varchar(64),"
                    + "amount decimal(12,2),"
                    + "active boolean"
                    + ")");
        }
    }

    @Test
    void readsColumnTypesNamesAndPrimaryKeyMetadata() throws Exception {
        Generator generator = new Generator(dataSource, new Handler());
        List<Generator.Column> columns;
        try (Connection connection = dataSource.getConnection()) {
            columns = generator.listColumn(connection, "SAMPLE_ACCOUNT");
        }
        Map<String, Generator.Column> byName = columns.stream()
                .collect(Collectors.toMap(Generator.Column::getColumnName, Function.identity()));

        assertEquals(4, columns.size());
        assertTrue(byName.get("ID").isPrim());
        assertFalse(byName.get("USER_NAME").isPrim());
        assertEquals("userName", byName.get("USER_NAME").getAttrName());
        assertEquals("VARCHAR", byName.get("USER_NAME").getJdbcType());
        assertEquals("String", byName.get("USER_NAME").getJavaType());
        assertEquals("java.math.BigDecimal", byName.get("AMOUNT").getJavaType());
        assertEquals("Boolean", byName.get("ACTIVE").getJavaType());
        assertEquals(Types.VARCHAR, byName.get("USER_NAME").getDataType().intValue());
    }

    @Test
    void abstractHandlerBuildsStableClassNamesForModulesAndBaseTables() {
        Handler handler = new Handler();

        assertEquals("com.example.system.table.AdminUser", handler.tableClassName("admin_user"));
        assertEquals("com.example.system.view.AdminUserVo", handler.voClassName("admin_user"));
        assertEquals("com.example.system.view.AdminUserBo", handler.boClassName("admin_user"));
        assertEquals("com.example.system.view.AdminUserDto", handler.dtoClassName("admin_user"));
        assertEquals("com.example.system.service.IAdminUserService",
                handler.serviceClassName("admin_user"));
        assertEquals("com.example.system.service.AdminUserServiceImpl",
                handler.serviceImplClassName("admin_user"));
        assertEquals("com.example.system.controller.AdminUserController",
                handler.controllerClassName("admin_user"));
        assertEquals("com.example.table.PublicProfile", handler.tableClassName("public_profile"));
    }

    @Test
    void generatorWritesEveryConfiguredTemplate(@TempDir Path output) throws Exception {
        Generator generator = new Generator(
                dataSource,
                new Handler(output.toString())
        );

        generator.generate();

        assertGenerated(output, "com/example/table/SampleAccount.java", "SampleAccount");
        assertGenerated(output, "com/example/view/SampleAccountVo.java", "SampleAccountVo");
        assertGenerated(output, "com/example/view/SampleAccountBo.java", "SampleAccountBo");
        assertGenerated(output, "com/example/view/SampleAccountDto.java", "SampleAccountDto");
        assertGenerated(output,
                "com/example/service/ISampleAccountService.java", "ISampleAccountService");
        assertGenerated(output,
                "com/example/service/SampleAccountServiceImpl.java", "SampleAccountServiceImpl");
        assertGenerated(output,
                "com/example/controller/SampleAccountController.java", "SampleAccountController");
    }

    private void assertGenerated(Path output, String relativePath, String typeName) throws Exception {
        Path file = output.resolve(relativePath);
        assertTrue(Files.isRegularFile(file), relativePath);
        String source = new String(Files.readAllBytes(file), StandardCharsets.UTF_8);
        assertTrue(source.contains(typeName), source);
    }

    static class Handler extends AbstractGeneratorHandler {
        private final String sourceDir;

        Handler() {
            this("target/generated-test-sources");
        }

        Handler(String sourceDir) {
            this.sourceDir = sourceDir;
        }

        @Override
        protected String basePackage() {
            return "com.example";
        }

        @Override
        protected String moduleName(String table) {
            return table.startsWith("admin_") ? "system" : "";
        }

        @Override
        public String author() {
            return "tests";
        }

        @Override
        public String sourceDir() {
            return sourceDir;
        }

        @Override
        public boolean support(String table) {
            return true;
        }
    }
}
