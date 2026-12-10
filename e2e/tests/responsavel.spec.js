import { test, expect } from '../support/fixtures.js';
import { ResponsavelDashboard } from '../pages/ProfessorDashboard.js';
import { ResponsavelCloseOfferPage } from '../pages/ResponsavelCloseOfferPage.js';
import { ResponsavelEnrollmentPage } from '../pages/ResponsavelEnrollmentPage.js';
import { ResponsavelOfferDetailsPage } from '../pages/ResponsavelOfferDetailsPage.js';
import { MENSAGENS, STATUS } from '../support/constantes.js';

test.describe('Professor responsável', () => {
  test('PR.01 RN-2/RN-4: conclui o relatório vendo a avaliação do supervisor e o status muda para "concluído pelo responsável"', async ({ page, criarCenario, autenticarComo }) => {
    const cenario = await criarCenario();
    await cenario.levarAte('RELATORIO_APROVADO_SUPERVISOR');
    await autenticarComo(cenario.responsavel);
    const conclusao = new ResponsavelEnrollmentPage(page);
    await conclusao.abrir(cenario.oferta.id, cenario.aluno.alunoId);
    await expect(conclusao.avaliacaoDoSupervisor).toContainText('B — Bom');

    await conclusao.concluirRelatorio({ parecer: 'Relatório aprovado.', frequencia: '95', nota: 'A' });

    await expect(conclusao.alertaSucesso).toHaveText(MENSAGENS.RELATORIO_CONCLUIDO);
    await expect(conclusao.status).toHaveText(STATUS.CONCLUIDO_RESPONSAVEL);
  });

  test('PR.02 RN-2/RN-4: analisa a documentação enviada e o status muda para "concluído pelo responsável"', async ({ page, criarCenario, autenticarComo }) => {
    const cenario = await criarCenario();
    await cenario.levarAte('DOCUMENTACAO_ENVIADA');
    await autenticarComo(cenario.responsavel);
    const painel = new ResponsavelDashboard(page);
    const analise = new ResponsavelEnrollmentPage(page);
    await painel.abrir();
    await expect(painel.acaoDoAluno(cenario.oferta.nome, cenario.aluno.nome)).toHaveText('Analisar documentação');

    await painel.abrirAluno(cenario.oferta.nome, cenario.aluno.nome);
    await analise.analisarDocumentacao({ parecer: 'Documentação comprova a experiência.', frequencia: '100', nota: 'A' });

    await expect(analise.alertaSucesso).toHaveText(MENSAGENS.DOCUMENTACAO_ANALISADA);
    await expect(analise.status).toHaveText(STATUS.CONCLUIDO_RESPONSAVEL);
  });

  test('PR.03 RN-4: com todos os alunos concluídos, o encerramento deixa a oferta aguardando o secretário', async ({ page, criarCenario, autenticarComo }) => {
    const cenario = await criarCenario();
    await cenario.levarAte('CONCLUIDO_RESPONSAVEL');
    await autenticarComo(cenario.responsavel);
    const painel = new ResponsavelDashboard(page);
    const encerramento = new ResponsavelCloseOfferPage(page);
    await painel.abrir();

    await painel.encerrarOferta(cenario.oferta.nome);
    await encerramento.encerrar('A turma teve bom desempenho; o plano de trabalho deve ser mais detalhado.');

    await expect(page).toHaveURL('/professor/responsavel');
    await expect(painel.cartaoDaOferta(cenario.oferta.nome)).toContainText(STATUS.OFERTA_AGUARDANDO_SECRETARIO);
  });

  test('PR.04 RN-1: lista a oferta com o aluno e seu status e, nos detalhes, busca o aluno pelo nome', async ({ page, criarCenario, autenticarComo }) => {
    const cenario = await criarCenario();
    await autenticarComo(cenario.responsavel);
    const painel = new ResponsavelDashboard(page);
    const detalhes = new ResponsavelOfferDetailsPage(page);
    await painel.abrir();
    await expect(painel.statusDoAluno(cenario.oferta.nome, cenario.aluno.nome)).toHaveText(STATUS.NAO_ENVIADO);
    await painel.verOferta(cenario.oferta.nome);
    await expect(detalhes.linhaDoAluno(cenario.aluno.nome)).toBeVisible();

    await detalhes.buscar('Nome que não existe nesta oferta');

    await expect(detalhes.mensagemSemResultado).toBeVisible();
    await expect(detalhes.linhaDoAluno(cenario.aluno.nome)).toHaveCount(0);
  });
});
