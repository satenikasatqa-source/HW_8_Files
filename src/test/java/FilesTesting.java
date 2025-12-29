import com.codeborne.pdftest.PDF;
import com.codeborne.xlstest.XLS;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.opencsv.CSVParser;
import com.opencsv.CSVReader;
import com.opencsv.CSVReaderBuilder;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import com.opencsv.CSVParserBuilder;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import static org.junit.jupiter.api.Assertions.*;

public class FilesTesting {

    @Test
    @DisplayName("Should list files from ZIP archive")
    void shouldReadFilesFromZipArchive() throws Exception {
        ClassLoader cl = getClass().getClassLoader();
        InputStream is = cl.getResourceAsStream("ForTest.zip");

        if (is == null) {
            throw new FileNotFoundException("ForTest.zip not found in resources");
        }

        try (ZipInputStream zis = new ZipInputStream(is)) {
            ZipEntry entry;
            while ((entry = zis.getNextEntry()) != null) {
                System.out.println("Found file: " + entry.getName());
            }
        }
    }

    @Test
    @DisplayName("PDF inside ZIP should contain 'Lorem ipsum'")
    void pdfFileTestShouldWorkCorrectly() throws Exception {

        InputStream is = getClass().getClassLoader().getResourceAsStream("ForTest.zip");
        assertNotNull(is, "ForTest.zip not found");

        boolean pdfFound = false;

        try (ZipInputStream zipInputStream = new ZipInputStream(is)) {
            ZipEntry entry;

            while ((entry = zipInputStream.getNextEntry()) != null) {
                if (!entry.isDirectory() && entry.getName().toLowerCase().endsWith(".pdf")) {
                    pdfFound = true;

                    ByteArrayOutputStream buffer = new ByteArrayOutputStream();
                    byte[] data = new byte[4096];
                    int n;

                    while ((n = zipInputStream.read(data)) != -1) {
                        buffer.write(data, 0, n);
                    }
                    PDF pdf = new PDF(buffer.toByteArray());
                    assertTrue(pdf.text.contains("Lorem ipsum"),
                            "PDF does not contain expected text");
                }
            }
        }

        assertTrue(pdfFound, "No PDF file found in ZIP");
    }

    @Test
    @DisplayName("CSV file should contain expected header")
    void csvFileTestShouldWorkCorrectly() throws Exception {

        InputStream is = getClass().getClassLoader().getResourceAsStream("ForTest.zip");
        assertNotNull(is, "ForTest.zip not found");

        boolean csvFound = false;

        try (ZipInputStream zipInputStream = new ZipInputStream(is)) {
            ZipEntry entry;

            while ((entry = zipInputStream.getNextEntry()) != null) {
                if (!entry.isDirectory() && entry.getName().toLowerCase().endsWith(".csv")) {
                    csvFound = true;

                    ByteArrayOutputStream buffer = new ByteArrayOutputStream();
                    byte[] data = new byte[4096];
                    int n;
                    while ((n = zipInputStream.read(data)) != -1) {
                        buffer.write(data, 0, n);
                    }
                    byte[] csvBytes = buffer.toByteArray();

                    CSVParser parser = new CSVParserBuilder()
                            .withSeparator(';')
                            .build();

                    try (CSVReader reader = new CSVReaderBuilder(
                            new InputStreamReader(new ByteArrayInputStream(csvBytes),
                                    java.nio.charset.StandardCharsets.UTF_8))
                            .withCSVParser(parser)
                            .build()) {

                        String[] header = reader.readNext();
                        assertNotNull(header);


                        for (int i = 0; i < header.length; i++) header[i] = header[i].trim();

                        System.out.println("=== CSV HEADER ===");
                        System.out.println(String.join(" | ", header));

                        System.out.println("=== CSV ROWS ===");
                        String[] row;
                        while ((row = reader.readNext()) != null) {
                            for (int i = 0; i < row.length; i++) row[i] = row[i].trim();
                            System.out.println(String.join(" | ", row));
                        }

                        assertArrayEquals(
                                new String[]{"Username", "Identifier", "First name", "Last name"},
                                header
                        );
                    }
                }
            }
        }

        assertTrue(csvFound, "CSV file not found in ZIP");
    }

    @Test
    @DisplayName("CSV file should contain expected info")
    void xlsxFileTestShouldWorkCorrectly() throws Exception {

        InputStream is = getClass().getClassLoader().getResourceAsStream("ForTest.zip");
        assertNotNull(is, "ForTest.zip not found");

        boolean xlsxFound = false;

        try (ZipInputStream zipInputStream = new ZipInputStream(is)) {
            ZipEntry entry;

            while ((entry = zipInputStream.getNextEntry()) != null) {

                if (!entry.isDirectory() && entry.getName().toLowerCase().endsWith(".xlsx")) {
                    xlsxFound = true;

                    ByteArrayOutputStream buffer = new ByteArrayOutputStream();
                    byte[] data = new byte[4096];
                    int n;
                    while ((n = zipInputStream.read(data)) != -1) {
                        buffer.write(data, 0, n);
                    }
                    XLS xls = new XLS(buffer.toByteArray());

                    Sheet sheet = xls.excel.getSheetAt(0);
                    Row header = sheet.getRow(0);
                    assertNotNull(header, "Header row is missing");

                    DataFormatter fmt = new DataFormatter();

                    System.out.println("=== XLSX CONTENT ===");
                    for (int r = 0; r <= sheet.getLastRowNum(); r++) {
                        Row row = sheet.getRow(r);
                        if (row == null) continue;

                        StringBuilder line = new StringBuilder();
                        for (int c = 0; c < 4; c++) {
                            line.append(fmt.formatCellValue(row.getCell(c)).trim()).append(" | ");
                        }
                        System.out.println(line);
                    }

                    assertEquals("Username", fmt.formatCellValue(header.getCell(0)).trim());
                    assertEquals("Identifier", fmt.formatCellValue(header.getCell(1)).trim());
                    assertEquals("First name", fmt.formatCellValue(header.getCell(2)).trim());
                    assertEquals("Last name", fmt.formatCellValue(header.getCell(3)).trim());
                }
            }
        }

        assertTrue(xlsxFound, "No XLSX file found in ZIP");
    }

    @Test
    @DisplayName("JSON file should be parsed correctly")
    void jsonParsingTest() throws Exception {
        InputStream is = getClass().getClassLoader().getResourceAsStream("user.json");
        assertNotNull(is);

        ObjectMapper mapper = new ObjectMapper();
        com.yourname.model.User user = mapper.readValue(is, com.yourname.model.User.class);

        assertEquals("booker12", user.username);
        assertEquals(1, user.orders.size());
        assertEquals("A-1001", user.orders.get(0).orderId);

        System.out.println("User: " + user.username);
        System.out.println("Email: " + user.email);

        for (com.yourname.model.User.Order order : user.orders) {
            System.out.println("Order ID: " + order.orderId);
            System.out.println("Created: " + order.createdAt);
        }

    }
}

