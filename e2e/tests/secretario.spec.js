import { test, expect } from '../support/fixtures.js';
import { OfferCreatePage } from '../pages/OfferCreatePage.js';
import { OfferDetailsPage } from '../pages/OfferDetailsPage.js';
import { OffersListPage } from '../pages/OffersListPage.js';
import { StudentDetailsPage } from '../pages/StudentDetailsPage.js';
import { MENSAGENS, STATUS, USUARIOS } from '../support/constantes.js';
import { novaOferta, novoAluno } from '../support/dados.js';

test.describe('Secretário', () => {
  test.beforeEach(async ({ autenticarComo }) => {
    await autenticarComo(USUARIOS.secretario);
  });

  test('S.01 RN-1/RN-3: cria a oferta com o professor responsável escolhido e abre os detalhes "Em andamento"', async ({ page }) => {
    const oferta = novaOferta();
    const criacao = new OfferCreatePage(page);
    const detalhes = new OfferDetailsPage(page);
    await criacao.abrir();

    await criacao.criar(oferta);

    await expect(page).toHaveURL(/\/secretaria\/ofertas\/\d+$/);
    await expect(detalhes.titulo).toHaveText(oferta.nome);
    await expect(detalhes.statusDaOferta).toHaveText(STATUS.OFERTA_EM_ANDAMENTO);
    await expect(page.getByText(`Responsável: ${oferta.professor}`)).toBeVisible();
  });

  test('S.02 RN-1/RN-2: adiciona um aluno novo à oferta, que passa a constar como "Não enviado"', async ({ page, apiComo }) => {
    const aluno = novoAluno();
    const api = await apiComo(USUARIOS.secretario);
    const { id } = await api.criarOferta(novaOferta());
    const detalhes = new OfferDetailsPage(page);
    await detalhes.abrir(id);
    await expect(detalhes.mensagemSemAlunos).toBeVisible();

    await detalhes.adicionarAluno(aluno);

    await expect(detalhes.alertaSucesso).toHaveText(MENSAGENS.ALUNO_ADICIONADO);
    await expect(detalhes.tituloDosAlunos).toHaveText('Alunos inscritos (1)');
    await expect(detalhes.linhaDoAluno(aluno.nome)).toContainText(aluno.email);
    await expect(detalhes.linhaDoAluno(aluno.nome)).toContainText(STATUS.NAO_ENVIADO);
  });

  test('S.03 RN-2/RN-3: da lista, abre a oferta e o aluno e vê o status e o histórico de mudanças', async ({ page, criarCenario }) => {
    const cenario = await criarCenario();
    await cenario.levarAte('PLANO_ENVIADO');
    const ofertas = new OffersListPage(page);
    const detalhes = new OfferDetailsPage(page);
    const aluno = new StudentDetailsPage(page);
    await ofertas.abrir();
    await expect(ofertas.statusDaOferta(cenario.oferta.nome)).toHaveText(STATUS.OFERTA_EM_ANDAMENTO);

    await ofertas.abrirDetalhes(cenario.oferta.nome);
    await expect(detalhes.linhaDoAluno(cenario.aluno.nome)).toContainText(STATUS.PLANO_ENVIADO);
    await detalhes.verDetalhesDoAluno(cenario.aluno.nome);

    await expect(aluno.dado('Nome')).toHaveText(cenario.aluno.nome);
    await expect(aluno.dado('Status atual')).toHaveText(STATUS.PLANO_ENVIADO);
    await expect(aluno.dado('Supervisor')).toHaveText(cenario.supervisor.nome);
    await expect(aluno.registrosDoHistorico.filter({ hasText: 'Plano de trabalho enviado' })).toHaveCount(1);
  });

  test('S.04 RN-1: o botão de encerrar só fica disponível quando a oferta aguarda o secretário', async ({ page, criarCenario }) => {
    test.fail(true, 'BUG: OfferDetailsPage.jsx exibe "Encerrar oferta" em qualquer status da oferta (inclusive "Em andamento").');
    const cenario = await criarCenario();
    const detalhes = new OfferDetailsPage(page);
    await detalhes.abrir(cenario.oferta.id);
    await expect(detalhes.statusDaOferta).toHaveText(STATUS.OFERTA_EM_ANDAMENTO);

    await expect(detalhes.botaoEncerrar).toBeHidden();
  });
});
