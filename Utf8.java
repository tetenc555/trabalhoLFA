import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.StandardCharsets;

// Decodificação UTF-8 estrita, usada pelo terminal e pela parte Web: bytes
// inválidos são erro, em vez de virarem U+FFFD em silêncio como em
// new String(bytes, UTF_8).
final class Utf8 {

    private Utf8() {
    }

    static String decodificar(byte[] bytes) throws CharacterCodingException {
        // newDecoder() reporta entradas malformadas por padrão.
        return StandardCharsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(bytes)).toString();
    }
}
