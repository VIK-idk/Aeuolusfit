package com.example.aeuolusfit;

import com.google.firebase.ai.type.Content;
import com.google.firebase.ai.type.TextPart;
import java.util.ArrayList;
import java.util.List;
import org.junit.Test;
import static org.junit.Assert.*;

public class AsistenteRepositoryTest {
    @Test public void preguntaDeSeguimientoConservaRolesYOrden() {
        List<Content> turno = AsistenteRepository.preparar("¿Y si llueve?", "Sugerencia: abrigo",
                List.of(new MensajeChat("¿Qué me pongo?", true, ""),
                        new MensajeChat("Un abrigo", false, "")));
        assertEquals(5, turno.size());
        assertEquals("user", turno.get(2).getRole());
        assertEquals("model", turno.get(3).getRole());
        assertEquals("¿Y si llueve?", ((TextPart) turno.get(4).getParts().get(0)).getText());
    }

    @Test public void limitaElHistorialYEvitaMensajesVacios() {
        List<MensajeChat> historial = new ArrayList<>();
        for (int i = 0; i < 40; i++) historial.add(new MensajeChat("Mensaje " + i, true, ""));
        historial.add(new MensajeChat("  ", false, ""));
        List<Content> turno = AsistenteRepository.preparar("Hola", "Sin datos", historial);
        assertEquals(14, turno.size());
        assertEquals("Mensaje 29", ((TextPart) turno.get(2).getParts().get(0)).getText());
    }
}
