package fr.diner.supervisor;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

/**
 * Tests unitaires : comportement de base du superviseur,
 * puis failles "fonctionnelles" (sans concurrence).
 */
class SupervisorServiceTest {

    private final SupervisorService supervisor = new SupervisorService(5, 0);

    // ---------- Comportement attendu ----------

    @Test
    void toutesLesFourchettesSontLibresAuDepart() {
        for (int f = 1; f <= 5; f++) {
            assertThat(supervisor.isFree(f)).isTrue();
        }
    }

    @Test
    void prendreUneFourchetteLibreReussit() {
        assertThat(supervisor.take(1, 1)).isTrue();
        assertThat(supervisor.isFree(1)).isFalse();
        assertThat(supervisor.owners().get(1)).isEqualTo(1);
    }

    @Test
    void prendreUneFourchetteDejaPriseEchoue() {
        supervisor.take(1, 1);
        assertThat(supervisor.take(1, 2)).isFalse();
        assertThat(supervisor.owners().get(1)).isEqualTo(1);
    }

    @Test
    void rendreUneFourchetteLaLibere() {
        supervisor.take(1, 1);
        supervisor.release(1, 1);
        assertThat(supervisor.isFree(1)).isTrue();
    }

    @Test
    void fourchetteInconnueRefusee() {
        assertThatThrownBy(() -> supervisor.take(6, 1)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> supervisor.isFree(0)).isInstanceOf(IllegalArgumentException.class);
    }

    // ---------- FAILLES ----------

    /** FAILLE : un philosophe peut rendre une fourchette qu'il ne possède pas. */
    @Test
    void faille_unPhilosopheRendLaFourchetteDUnAutre() {
        supervisor.take(1, 1);          // P1 mange avec F1
        supervisor.release(1, 3);       // P3 "rend" F1 alors qu'il ne l'a pas

        assertThat(supervisor.isFree(1)).isTrue();   // accepté !
        assertThat(supervisor.take(1, 2)).isTrue();  // P2 la prend alors que P1 croit toujours l'avoir
    }

    /** FAILLE : aucune vision globale, un philosophe peut accaparer des fourchettes qui ne sont pas les siennes. */
    @Test
    void faille_unPhilosophePeutPrendreToutesLesFourchettes() {
        for (int f = 1; f <= 5; f++) {
            assertThat(supervisor.take(f, 1)).isTrue();
        }
        // Plus personne d'autre ne peut manger
        for (int f = 1; f <= 5; f++) {
            assertThat(supervisor.isFree(f)).isFalse();
        }
    }

    /** FAILLE : si un philosophe tombe en panne en tenant une fourchette, elle n'est jamais rendue. */
    @Test
    void faille_fourchetteJamaisRecupereeApresPanne() throws InterruptedException {
        supervisor.take(2, 1);          // P1 prend F2 puis "plante"
        Thread.sleep(200);              // aucun délai d'expiration côté superviseur
        assertThat(supervisor.take(2, 2)).isFalse();
    }
}
