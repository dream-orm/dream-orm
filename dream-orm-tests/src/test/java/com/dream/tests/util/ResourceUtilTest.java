package com.dream.tests.util;

import com.dream.tests.fixtures.scan.ScannedOne;
import com.dream.tests.fixtures.scan.ScannedTwo;
import com.dream.util.resource.ResourceUtil;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

class ResourceUtilTest {

    @Test
    void opensClasspathResourcesAsStreams() throws Exception {
        InputStream input = ResourceUtil.getResourceAsStream(
                "com/dream/tests/fixtures/resource/sample.txt"
        );

        assertNotNull(input);
        assertEquals("dream-orm", read(input).trim());
    }

    @Test
    void scansAndLoadsEveryClassInAPackage() {
        List<Class> classes = ResourceUtil.getResourceAsClass(
                "com/dream/tests/fixtures/scan"
        );
        List<String> names = classes.stream()
                .map(Class::getName)
                .collect(Collectors.toList());

        assertTrue(names.contains(ScannedOne.class.getName()));
        assertTrue(names.contains(ScannedTwo.class.getName()));
    }

    private String read(InputStream input) throws Exception {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        byte[] buffer = new byte[32];
        int size;
        while ((size = input.read(buffer)) != -1) {
            output.write(buffer, 0, size);
        }
        return new String(output.toByteArray(), StandardCharsets.UTF_8);
    }
}
