package it.govpay.fdr.batch.utils.jackson3;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.module.SimpleModule;

import it.govpay.fdr.batch.Costanti;

/**
 * Unit tests for the Jackson 3 FlussoOffsetDateTimeDeserializer.
 * Tests security features like variable milliseconds and CET fallback.
 */
class FlussoOffsetDateTimeDeserializerTest {

    private static OffsetDateTime read(FlussoOffsetDateTimeDeserializer deserializer, String json) {
        SimpleModule module = new SimpleModule();
        module.addDeserializer(OffsetDateTime.class, deserializer);
        JsonMapper mapper = JsonMapper.builder().addModule(module).build();
        return mapper.readValue(json, OffsetDateTime.class);
    }

    @Test
    @DisplayName("Should deserialize with default format (with timezone)")
    void testDeserializeWithDefaultFormat() {
        OffsetDateTime result = read(new FlussoOffsetDateTimeDeserializer(), "\"2025-01-27T10:30:45.123+01:00\"");
        assertThat(result).isNotNull();
        assertThat(result.getYear()).isEqualTo(2025);
        assertThat(result.getMonthValue()).isEqualTo(1);
        assertThat(result.getDayOfMonth()).isEqualTo(27);
        assertThat(result.getHour()).isEqualTo(10);
        assertThat(result.getMinute()).isEqualTo(30);
        assertThat(result.getSecond()).isEqualTo(45);
        assertThat(result.getNano()).isEqualTo(123_000_000);
        assertThat(result.getOffset()).isEqualTo(ZoneOffset.ofHours(1));
    }

    @Test
    @DisplayName("Should deserialize with variable milliseconds format")
    void testDeserializeVariableMilliseconds() {
        FlussoOffsetDateTimeDeserializer deserializer =
            new FlussoOffsetDateTimeDeserializer(Costanti.PATTERN_YYYY_MM_DD_T_HH_MM_SS_MILLIS_VARIABILI);
        assertThat(read(deserializer, "\"2025-01-27T10:30:45.1\"").getNano()).isEqualTo(100_000_000);
        assertThat(read(deserializer, "\"2025-01-27T10:30:45.123\"").getNano()).isEqualTo(123_000_000);
        assertThat(read(deserializer, "\"2025-01-27T10:30:45.123456\"").getNano()).isEqualTo(123_456_000);
        assertThat(read(deserializer, "\"2025-01-27T10:30:45.123456789\"").getNano()).isEqualTo(123_456_789);
    }

    @Test
    @DisplayName("Should apply CET fallback when timezone is missing")
    void testCETFallback() {
        OffsetDateTime result = read(
            new FlussoOffsetDateTimeDeserializer(Costanti.PATTERN_YYYY_MM_DD_T_HH_MM_SS_MILLIS_VARIABILI),
            "\"2025-01-27T10:30:45.123\"");
        assertThat(result).isNotNull();
        assertThat(result.getOffset()).isEqualTo(ZoneOffset.ofHoursMinutes(1, 0));
        assertThat(result.getYear()).isEqualTo(2025);
        assertThat(result.getNano()).isEqualTo(123_000_000);
    }

    @Test
    @DisplayName("Should use provided timezone when present")
    void testUseProvidedTimezone() {
        OffsetDateTime result = read(
            new FlussoOffsetDateTimeDeserializer(Costanti.PATTERN_YYYY_MM_DD_T_HH_MM_SS_MILLIS_VARIABILI_XXX),
            "\"2025-01-27T10:30:45.123+05:00\"");
        assertThat(result).isNotNull();
        assertThat(result.getOffset()).isEqualTo(ZoneOffset.ofHours(5));
    }

    @Test
    @DisplayName("Should handle null JSON value")
    void testDeserializeNull() {
        assertThat(read(new FlussoOffsetDateTimeDeserializer(), "null")).isNull();
    }

    @Test
    @DisplayName("Should handle empty string")
    void testDeserializeEmptyString() {
        assertThat(read(new FlussoOffsetDateTimeDeserializer(), "\"\"")).isNull();
    }

    @Test
    @DisplayName("Should handle whitespace-only string")
    void testDeserializeWhitespaceString() {
        assertThat(read(new FlussoOffsetDateTimeDeserializer(), "\"   \"")).isNull();
    }

    @Test
    @DisplayName("Should handle UTC timezone (Z)")
    void testDeserializeUTC() {
        OffsetDateTime result = read(
            new FlussoOffsetDateTimeDeserializer(Costanti.PATTERN_YYYY_MM_DD_T_HH_MM_SS_MILLIS_VARIABILI_XXX),
            "\"2025-01-27T10:30:45.123Z\"");
        assertThat(result).isNotNull();
        assertThat(result.getOffset()).isEqualTo(ZoneOffset.UTC);
    }

    @Test
    @DisplayName("Should handle negative timezone offset")
    void testDeserializeNegativeOffset() {
        OffsetDateTime result = read(
            new FlussoOffsetDateTimeDeserializer(Costanti.PATTERN_YYYY_MM_DD_T_HH_MM_SS_MILLIS_VARIABILI_XXX),
            "\"2025-01-27T10:30:45.123-05:00\"");
        assertThat(result).isNotNull();
        assertThat(result.getOffset()).isEqualTo(ZoneOffset.ofHours(-5));
    }

    @Test
    @DisplayName("Should throw JacksonException for invalid date format")
    void testDeserializeInvalidFormat() {
        FlussoOffsetDateTimeDeserializer deserializer = new FlussoOffsetDateTimeDeserializer();
        assertThatThrownBy(() -> read(deserializer, "\"invalid-date-format\""))
            .isInstanceOf(JacksonException.class)
            .hasMessageContaining("Failed to parse OffsetDateTime");
    }

    @Test
    @DisplayName("parseOffsetDateTime should handle dates without milliseconds")
    void testParseWithoutMilliseconds() {
        FlussoOffsetDateTimeDeserializer deserializer =
            new FlussoOffsetDateTimeDeserializer(Costanti.PATTERN_YYYY_MM_DD_T_HH_MM_SS_MILLIS_VARIABILI);
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern(Costanti.PATTERN_YYYY_MM_DD_T_HH_MM_SS_MILLIS_VARIABILI);
        OffsetDateTime result = deserializer.parseOffsetDateTime("2025-01-27T10:30:45", formatter);
        assertThat(result).isNotNull();
        assertThat(result.getNano()).isEqualTo(0);
        assertThat(result.getOffset()).isEqualTo(ZoneOffset.ofHoursMinutes(1, 0));
    }

    @Test
    @DisplayName("parseOffsetDateTime should return null for null input")
    void testParseNullInput() {
        FlussoOffsetDateTimeDeserializer deserializer = new FlussoOffsetDateTimeDeserializer();
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern(Costanti.PATTERN_TIMESTAMP_3_YYYY_MM_DD_T_HH_MM_SS_SSSXXX);
        assertThat(deserializer.parseOffsetDateTime(null, formatter)).isNull();
    }

    @Test
    @DisplayName("parseOffsetDateTime should return null for empty input")
    void testParseEmptyInput() {
        FlussoOffsetDateTimeDeserializer deserializer = new FlussoOffsetDateTimeDeserializer();
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern(Costanti.PATTERN_TIMESTAMP_3_YYYY_MM_DD_T_HH_MM_SS_SSSXXX);
        assertThat(deserializer.parseOffsetDateTime("", formatter)).isNull();
    }

    @Test
    @DisplayName("Should handle dates at midnight")
    void testDeserializeMidnight() {
        OffsetDateTime result = read(
            new FlussoOffsetDateTimeDeserializer(Costanti.PATTERN_YYYY_MM_DD_T_HH_MM_SS_MILLIS_VARIABILI),
            "\"2025-01-27T00:00:00.000\"");
        assertThat(result).isNotNull();
        assertThat(result.getHour()).isEqualTo(0);
        assertThat(result.getMinute()).isEqualTo(0);
        assertThat(result.getSecond()).isEqualTo(0);
    }

    @Test
    @DisplayName("Should handle date without seconds with timezone (pagoPA format)")
    void testDeserializeDateWithoutSeconds() {
        OffsetDateTime result = read(
            new FlussoOffsetDateTimeDeserializer(Costanti.PATTERN_YYYY_MM_DD_T_HH_MM_SS_MILLIS_VARIABILI_XXX),
            "\"2025-12-09T00:00+01:00\"");
        assertThat(result).isNotNull();
        assertThat(result.getYear()).isEqualTo(2025);
        assertThat(result.getMonthValue()).isEqualTo(12);
        assertThat(result.getDayOfMonth()).isEqualTo(9);
        assertThat(result.getHour()).isEqualTo(0);
        assertThat(result.getMinute()).isEqualTo(0);
        assertThat(result.getSecond()).isEqualTo(0);
        assertThat(result.getOffset()).isEqualTo(ZoneOffset.ofHours(1));
    }

    @Test
    @DisplayName("Should handle date without seconds with UTC timezone")
    void testDeserializeDateWithoutSecondsUTC() {
        OffsetDateTime result = read(
            new FlussoOffsetDateTimeDeserializer(Costanti.PATTERN_YYYY_MM_DD_T_HH_MM_SS_MILLIS_VARIABILI_XXX),
            "\"2025-12-09T15:30Z\"");
        assertThat(result).isNotNull();
        assertThat(result.getHour()).isEqualTo(15);
        assertThat(result.getMinute()).isEqualTo(30);
        assertThat(result.getSecond()).isEqualTo(0);
        assertThat(result.getOffset()).isEqualTo(ZoneOffset.UTC);
    }

    @Test
    @DisplayName("Should handle date without seconds with negative offset")
    void testDeserializeDateWithoutSecondsNegativeOffset() {
        OffsetDateTime result = read(
            new FlussoOffsetDateTimeDeserializer(Costanti.PATTERN_YYYY_MM_DD_T_HH_MM_SS_MILLIS_VARIABILI_XXX),
            "\"2025-12-09T10:45-05:00\"");
        assertThat(result).isNotNull();
        assertThat(result.getHour()).isEqualTo(10);
        assertThat(result.getMinute()).isEqualTo(45);
        assertThat(result.getSecond()).isEqualTo(0);
        assertThat(result.getOffset()).isEqualTo(ZoneOffset.ofHours(-5));
    }

    @Test
    @DisplayName("Should handle date without seconds without timezone (fallback to CET)")
    void testDeserializeDateWithoutSecondsNoTimezone() {
        OffsetDateTime result = read(
            new FlussoOffsetDateTimeDeserializer(Costanti.PATTERN_YYYY_MM_DD_T_HH_MM_SS_MILLIS_VARIABILI),
            "\"2025-12-09T14:30\"");
        assertThat(result).isNotNull();
        assertThat(result.getHour()).isEqualTo(14);
        assertThat(result.getMinute()).isEqualTo(30);
        assertThat(result.getSecond()).isEqualTo(0);
        assertThat(result.getOffset()).isEqualTo(ZoneOffset.ofHours(1));
    }

    @Test
    @DisplayName("Should deserialize an instant written as epoch seconds")
    void testDeserializeEpochSeconds() {
        OffsetDateTime result = read(new FlussoOffsetDateTimeDeserializer(), "1786109246");
        assertThat(result).isNotNull();
        assertThat(result.getOffset()).isEqualTo(ZoneOffset.UTC);
        assertThat(result.toInstant()).isEqualTo(Instant.ofEpochSecond(1786109246L));
    }

    @Test
    @DisplayName("Should deserialize an instant written as epoch seconds with nanoseconds")
    void testDeserializeEpochSecondsWithNanos() {
        OffsetDateTime result = read(new FlussoOffsetDateTimeDeserializer(), "1786109996.570225000");
        assertThat(result).isNotNull();
        assertThat(result.getOffset()).isEqualTo(ZoneOffset.UTC);
        assertThat(result.toInstant()).isEqualTo(Instant.ofEpochSecond(1786109996L, 570_225_000));
    }

    @Test
    @DisplayName("Should reject an epoch value outside the representable range")
    void testDeserializeEpochFuoriRange() {
        assertThatThrownBy(() -> read(new FlussoOffsetDateTimeDeserializer(), "999999999999999999"))
            .hasMessageContaining("epoch");
    }

    @Test
    @DisplayName("Should handle dates at end of day")
    void testDeserializeEndOfDay() {
        OffsetDateTime result = read(
            new FlussoOffsetDateTimeDeserializer(Costanti.PATTERN_YYYY_MM_DD_T_HH_MM_SS_MILLIS_VARIABILI),
            "\"2025-01-27T23:59:59.999\"");
        assertThat(result).isNotNull();
        assertThat(result.getHour()).isEqualTo(23);
        assertThat(result.getMinute()).isEqualTo(59);
        assertThat(result.getSecond()).isEqualTo(59);
        assertThat(result.getNano()).isEqualTo(999_000_000);
    }

    // --- Issue #81: date senza fuso in ora Europe/Rome, date inesistenti e tipi non previsti ---

    private static final ZoneId ROMA = ZoneId.of("Europe/Rome");

    /** Ora locale di Roma, come viene salvata sul database dai processor. */
    private static LocalDateTime oraRoma(OffsetDateTime data) {
        return data.atZoneSameInstant(ROMA).toLocalDateTime();
    }

    @ParameterizedTest(name = "{0} -> {1}")
    @DisplayName("Ora Europe/Rome salvata, d'estate e d'inverno, con e senza fuso")
    @CsvSource({
        "2026-07-15T00:30:00.000+02:00, 2026-07-15T00:30:00",
        "2026-07-14T22:30:00.614239Z,   2026-07-15T00:30:00.614239",
        "2026-07-14T22:30:00Z,          2026-07-15T00:30:00",
        "2026-07-14T22:30Z,             2026-07-15T00:30:00",
        "2026-01-14T23:30:00Z,          2026-01-15T00:30:00",
        "2026-07-15T00:30:00,           2026-07-15T00:30:00",
        "2026-07-15T00:30:00.000,       2026-07-15T00:30:00",
        "2026-01-15T00:30:00,           2026-01-15T00:30:00",
        "2026-07-15T00:30,              2026-07-15T00:30:00"
    })
    void testOraRoma(String ricevuta, LocalDateTime attesa) {
        for (FlussoOffsetDateTimeDeserializer deserializer : List.of(
                new FlussoOffsetDateTimeDeserializer(),
                new FlussoOffsetDateTimeDeserializer(Costanti.PATTERN_YYYY_MM_DD_T_HH_MM_SS_MILLIS_VARIABILI_XXX))) {
            assertThat(oraRoma(read(deserializer, "\"" + ricevuta + "\""))).isEqualTo(attesa);
        }
    }

    @Test
    @DisplayName("Data estiva senza fuso: offset +02:00")
    void testDataEstivaSenzaFuso() {
        OffsetDateTime result = read(new FlussoOffsetDateTimeDeserializer(), "\"2025-07-15T10:00:00\"");
        assertThat(result.getOffset()).isEqualTo(ZoneOffset.ofHours(2));
        assertThat(result.getHour()).isEqualTo(10);
    }

    @ParameterizedTest
    @DisplayName("Date inesistenti rifiutate")
    @ValueSource(strings = {
        "2025-02-30T10:00:00",
        "2025-02-30T10:00:00.000+01:00",
        "2025-02-31T10:00:00Z",
        "2026-02-29T10:00:00Z",
        "2025-04-31T10:00:00.123456"
    })
    void testDateInesistenti(String data) {
        for (FlussoOffsetDateTimeDeserializer deserializer : List.of(
                new FlussoOffsetDateTimeDeserializer(),
                new FlussoOffsetDateTimeDeserializer(Costanti.PATTERN_YYYY_MM_DD_T_HH_MM_SS_MILLIS_VARIABILI_XXX))) {
            assertThatThrownBy(() -> read(deserializer, "\"" + data + "\""))
                .isInstanceOf(JacksonException.class);
        }
    }

    @Test
    @DisplayName("29 febbraio di un anno bisestile accettato")
    void testAnnoBisestile() {
        OffsetDateTime result = read(new FlussoOffsetDateTimeDeserializer(), "\"2028-02-29T10:00:00Z\"");
        assertThat(result.getDayOfMonth()).isEqualTo(29);
    }

    @ParameterizedTest
    @DisplayName("Valori di tipo non previsto rifiutati")
    @ValueSource(strings = {"true", "false", "{\"x\":1}", "[1]"})
    void testTipiNonPrevisti(String json) {
        assertThatThrownBy(() -> read(new FlussoOffsetDateTimeDeserializer(), json))
            .isInstanceOf(JacksonException.class);
    }

    @Test
    @DisplayName("Valore di tipo non previsto in un oggetto: errore, non null")
    void testTipoNonPrevistoInOggetto() {
        SimpleModule module = new SimpleModule();
        module.addDeserializer(OffsetDateTime.class, new FlussoOffsetDateTimeDeserializer());
        JsonMapper mapper = JsonMapper.builder().addModule(module).build();
        assertThatThrownBy(() -> mapper.readValue("{\"data\":true}", Contenitore.class))
            .isInstanceOf(JacksonException.class);
    }

    record Contenitore(OffsetDateTime data) {}
}
