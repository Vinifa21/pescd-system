import { test, expect } from '../support/fixtures.js';
import { SupervisorDashboard } from '../pages/ProfessorDashboard.js';
import { SupervisorEnrollmentPage } from '../pages/SupervisorEnrollmentPage.js';
import { MENSAGENS, STATUS } from '../support/constantes.js';
import { dadosDoPlano } from '../support/dados.js';

test.describe('Professor supervisor', () => {
  test('PS.01 RN-1/RN-2/RN-3: o painel lista a oferta e o aluno supervisionado, com status e ação pendente', async ({ page, criarCenario, autenticarComo }) => {
    const cenario = await criarCenario();
    await cenario.levarAte('PLANO_ENVIADO');
    await autenticarComo(cenario.supervisor);
    const painel = new SupervisorDashboard(page);

    await painel.abrir();

    const { oferta, aluno } = cenario;
    await expect(painel.cartaoDaOferta(oferta.nome)).toContainText(oferta.semestre);
    await expect(painel.statusDoAluno(oferta.nome, aluno.nome)).toHaveText(STATUS.PLANO_ENVIADO);
    await expect(painel.acaoDoAluno(oferta.nome, aluno.nome)).toHaveText('Aprovar plano');
  });

  test('PS.02 RN-2/RN-4: aprova o plano vendo os dados do aluno e o status muda para "plano aprovado"', async ({ page, criarCenario, autenticarComo }) => {
    const cenario = await criarCenario();
    await cenario.levarAte('PLANO_ENVIADO');
    await autenticarComo(cenario.supervisor);
    const painel = new SupervisorDashboard(page);
    const aprovacao = new SupervisorEnrollmentPage(page);
    await painel.abrir();
    await painel.abrirAluno(cenario.oferta.nome, cenario.aluno.nome);
    await expect(aprovacao.dado('Nome da disciplina')).toHaveText(dadosDoPlano().nome);

    await aprovacao.aprovarPlano('Plano coerente com a disciplina.');

    await expect(aprovacao.alertaSucesso).toHaveText(MENSAGENS.PLANO_APROVADO);
    await expect(aprovacao.status).toHaveText(STATUS.PLANO_APROVADO);
  });

  test('PS.03 RN-3: a frequência já vem preenchida com o valor informado pelo aluno', async ({ page, criarCenario, autenticarComo }) => {
    test.fail(true, 'BUG: SupervisorEnrollmentPage.jsx inicia o campo de frequência vazio, em vez de usar o valor do aluno.');
    const cenario = await criarCenario();
    await cenario.levarAte('RELATORIO_ENVIADO');
    await autenticarComo(cenario.supervisor);
    const aprovacao = new SupervisorEnrollmentPage(page);

    await aprovacao.abrir(cenario.oferta.id, cenario.aluno.alunoId);

    await expect(aprovacao.status).toHaveText(STATUS.RELATORIO_ENVIADO);
    await expect(aprovacao.campoFrequencia).toHaveValue('85');
  });
});
