import { test, expect } from '../support/fixtures.js';
import { DocumentationPage } from '../pages/DocumentationPage.js';
import { EnrollmentDetailsPage } from '../pages/EnrollmentDetailsPage.js';
import { EnrollmentsPage } from '../pages/EnrollmentsPage.js';
import { ReportPage } from '../pages/ReportPage.js';
import { WorkPlanPage } from '../pages/WorkPlanPage.js';
import { pdf } from '../support/arquivos.js';
import { STATUS, USUARIOS } from '../support/constantes.js';
import { dadosDaDocumentacao, dadosDoPlano } from '../support/dados.js';

test.describe('Aluno', () => {
  test('AL.01 RN-1: a lista de ofertas mostra nome, semestre, status e o professor responsável', async ({ page, criarCenario, autenticarComo }) => {
    test.fail(true, 'BUG: EnrollmentsPage.jsx não exibe o professor responsável, exigido pela RN-1.');
    const cenario = await criarCenario();
    await autenticarComo(cenario.credenciaisDoAluno);
    const ofertas = new EnrollmentsPage(page);

    await ofertas.abrir();

    const linha = ofertas.linhaDaOferta(cenario.oferta.nome);
    await expect(linha).toContainText(cenario.oferta.semestre);
    await expect(linha).toContainText(STATUS.NAO_ENVIADO);
    await expect(linha).toContainText(USUARIOS.levada.nome);
  });

  test('AL.02 RN-1/RN-4: envia o plano com o supervisor escolhido e o status muda para "plano enviado"', async ({ page, criarCenario, autenticarComo }) => {
    const cenario = await criarCenario();
    await autenticarComo(cenario.credenciaisDoAluno);
    const plano = dadosDoPlano();
    const envio = new WorkPlanPage(page);
    const detalhes = new EnrollmentDetailsPage(page);
    await envio.abrir(cenario.aluno.inscricaoId);

    await envio.preencher({ ...plano, supervisor: cenario.supervisor.nome });
    await envio.anexar(pdf('plano.pdf'));
    await envio.enviar();

    await expect(page).toHaveURL(`/aluno/ofertas/${cenario.aluno.inscricaoId}`);
    await expect(detalhes.status).toHaveText(STATUS.PLANO_ENVIADO);
    await expect(detalhes.cartaoDoPlano).toContainText(plano.nome);
    await expect(detalhes.cartaoDoPlano).toContainText(cenario.supervisor.nome);
    await expect(detalhes.cartaoDoPlano).toContainText('plano.pdf');
  });

  test('AL.03 RN-1/RN-4: envia a documentação e o status muda para "documentação enviada"', async ({ page, criarCenario, autenticarComo }) => {
    const cenario = await criarCenario();
    await autenticarComo(cenario.credenciaisDoAluno);
    const documentacao = dadosDaDocumentacao();
    const envio = new DocumentationPage(page);
    const detalhes = new EnrollmentDetailsPage(page);
    await envio.abrir(cenario.aluno.inscricaoId);

    await envio.preencher(documentacao);
    await envio.anexar(pdf('documentacao.pdf'));
    await envio.enviar();

    await expect(detalhes.status).toHaveText(STATUS.DOCUMENTACAO_ENVIADA);
    await expect(detalhes.cartaoDaDocumentacao).toContainText(documentacao.instituicao);
    await expect(detalhes.cartaoDaDocumentacao).toContainText(`${documentacao.cargaHoraria} h`);
  });

  test('AL.04 PC-4/RN-4: com o plano aprovado, envia o relatório e o status muda para "relatório enviado"', async ({ page, criarCenario, autenticarComo }) => {
    const cenario = await criarCenario();
    await cenario.levarAte('PLANO_APROVADO');
    await autenticarComo(cenario.credenciaisDoAluno);
    const detalhes = new EnrollmentDetailsPage(page);
    const envio = new ReportPage(page);
    await detalhes.abrir(cenario.aluno.inscricaoId);
    await expect(detalhes.status).toHaveText(STATUS.PLANO_APROVADO);

    await detalhes.acaoEnviarRelatorio.click();
    await envio.preencher({ frequencia: '85' });
    await envio.anexar(pdf('relatorio.pdf'));
    await envio.enviar();

    await expect(detalhes.status).toHaveText(STATUS.RELATORIO_ENVIADO);
    await expect(detalhes.cartaoDoRelatorio).toContainText('85%');
  });
});
