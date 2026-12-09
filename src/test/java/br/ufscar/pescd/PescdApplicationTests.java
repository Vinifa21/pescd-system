package br.ufscar.pescd;

import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
@Disabled("Requer banco PostgreSQL ativo para carregar o contexto completo")
class PescdApplicationTests {

	@Test
	void contextLoads() {
	}

}
