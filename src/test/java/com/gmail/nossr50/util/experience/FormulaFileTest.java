package com.gmail.nossr50.util.experience;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.charset.StandardCharsets;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import com.gmail.nossr50.datatypes.experience.FormulaType;

import static org.junit.Assert.*;

public class FormulaFileTest {
    @Rule public TemporaryFolder folder = new TemporaryFolder();

    @Test public void oldFilesRemainIntactUntilFormulaChanges() throws Exception {
        Path file = folder.newFile("formula.yml").toPath();
        byte[] prior = "# Old installation\nPrevious_Formula: LINEAR\n".getBytes(StandardCharsets.UTF_8);
        Files.write(file, prior);
        FormulaManager formulas = new FormulaManager(file);
        assertTrue(formulas.saveChecked());
        assertArrayEquals(prior, Files.readAllBytes(file));
        formulas.setPreviousFormulaType(FormulaType.EXPONENTIAL);
        assertTrue(formulas.saveChecked());
        assertEquals(FormulaType.EXPONENTIAL, new FormulaManager(file).getPreviousFormulaType());
    }

    @Test public void invalidOrDuplicateValuesCannotChangeXpSilently() throws Exception {
        Path file = folder.newFile("formula.yml").toPath();
        for (String text : new String[] {"", "Previous_Formula: broken", "Previous_Formula: LINEAR\nPrevious_Formula: UNKNOWN",
                "Previous_Formula: [", "Wrong_key: EXPONENTIAL"}) {
            byte[] bytes = text.getBytes(StandardCharsets.UTF_8);
            Files.write(file, bytes);
            try {
                new FormulaManager(file);
                fail("Bad formula accepted");
            } catch (IllegalStateException e) {
                assertTrue(e.getMessage().contains("formula.yml"));
            }
            assertArrayEquals(bytes, Files.readAllBytes(file));
        }
    }
}
