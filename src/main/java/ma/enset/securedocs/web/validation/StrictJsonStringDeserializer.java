package ma.enset.securedocs.web.validation;

import tools.jackson.core.JacksonException;
import tools.jackson.core.JsonParser;
import tools.jackson.core.JsonToken;
import tools.jackson.databind.DeserializationContext;
import tools.jackson.databind.deser.std.StdDeserializer;

/** Rejects JSON numbers, booleans and containers where the API contract requires a string. */
public final class StrictJsonStringDeserializer extends StdDeserializer<String> {
    public StrictJsonStringDeserializer() {
        super(String.class);
    }

    @Override
    public String deserialize(JsonParser parser, DeserializationContext context) throws JacksonException {
        if (!parser.hasToken(JsonToken.VALUE_STRING)) {
            return context.reportInputMismatch(String.class, "Expected a JSON string, got %s", parser.currentToken());
        }
        return parser.getText();
    }
}
