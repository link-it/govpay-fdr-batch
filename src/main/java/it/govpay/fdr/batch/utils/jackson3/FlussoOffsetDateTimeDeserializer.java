package it.govpay.fdr.batch.utils.jackson3;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.DateTimeException;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeParseException;

import tools.jackson.core.JsonParser;
import tools.jackson.databind.DeserializationContext;

import it.govpay.common.utils.DateTimePatterns;

/**
 * Deserializer Jackson 3 per le date dei flussi.
 * <p>
 * Le date in formato testo sono lette da {@link it.govpay.common.utils.OffsetDateTimeDeserializer}:
 * secondi e frazioni di secondo (1-9 cifre) facoltativi, fuso mantenuto se presente,
 * altrimenti data in ora {@value DateTimePatterns#DEFAULT_TIME_ZONE} con l'ora legale;
 * le date inesistenti (es. 30 febbraio) e i valori di tipo non previsto sono rifiutati.
 * <p>
 * In piu' sono accettate le date numeriche, espresse come secondi dall'epoch, usate
 * nei tracciati depositati su file system.
 */
public class FlussoOffsetDateTimeDeserializer extends it.govpay.common.utils.OffsetDateTimeDeserializer {

	private static final long serialVersionUID = 1L;

	/**
	 * Costruttore di default, con il formato timestamp a tre cifre di millisecondi.
	 */
	public FlussoOffsetDateTimeDeserializer() {
		super();
	}

	/**
	 * Costruttore con pattern di formato personalizzato.
	 *
	 * @param format il pattern di formato data da provare per primo
	 */
	public FlussoOffsetDateTimeDeserializer(String format) {
		super(format);
	}

	@Override
	public OffsetDateTime deserialize(JsonParser jsonParser, DeserializationContext ctxt) {
		if (jsonParser.currentToken().isNumeric()) {
			try {
				return parseEpochSeconds(jsonParser.getDecimalValue());
			} catch (ArithmeticException | DateTimeException e) {
				return ctxt.reportInputMismatch(OffsetDateTime.class,
						"Failed to parse OffsetDateTime from epoch: %s", e.getMessage());
			}
		}

		try {
			return super.deserialize(jsonParser, ctxt);
		} catch (DateTimeParseException e) {
			return ctxt.reportInputMismatch(OffsetDateTime.class,
					"Failed to parse OffsetDateTime: %s", e.getMessage());
		}
	}

	/**
	 * Converte un istante espresso come secondi dall'epoch, con eventuale parte
	 * frazionaria fino al nanosecondo (es. {@code 1786109246.000000000}).
	 * <p>
	 * Le API pagoPA serializzano gli {@code Instant} come stringa ISO, ma i tracciati
	 * depositati su file system possono arrivare da esportazioni che li scrivono come
	 * numero: senza questa gestione la data verrebbe silenziosamente persa.
	 * <p>
	 * Il valore e' un istante assoluto, quindi viene restituito con offset UTC; la
	 * conversione al fuso applicativo resta in carico ai processor.
	 */
	private static OffsetDateTime parseEpochSeconds(BigDecimal epochSeconds) {
		long secondi = epochSeconds.longValue();
		int nanos = epochSeconds.subtract(BigDecimal.valueOf(secondi))
				.movePointRight(9)
				.setScale(0, RoundingMode.DOWN)
				.intValueExact();
		return Instant.ofEpochSecond(secondi, nanos).atOffset(ZoneOffset.UTC);
	}
}
