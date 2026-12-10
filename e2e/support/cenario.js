import { PescdApi } from './api.js';
import { pdf } from './arquivos.js';
import { RESPONSAVEL_PADRAO, SUPERVISOR_PADRAO, USUARIOS } from './constantes.js';
import { dadosDaDocumentacao, dadosDoPlano, novaOferta, novoAluno } from './dados.js';

// Ordem do fluxo de estágio (AL.02 -> PS.02 -> AL.04 -> PS.03 -> PR.01).
const ETAPAS_DO_ESTAGIO = [
  'NAO_ENVIADO',
  'PLANO_ENVIADO',
  'PLANO_APROVADO',
  'RELATORIO_ENVIADO',
  'RELATORIO_APROVADO_SUPERVISOR',
  'CONCLUIDO_RESPONSAVEL',
];

const FREQUENCIA_DO_ALUNO = 85;
const AVALIACAO = { parecer: 'Avaliação registrada pelo teste E2E', frequencia: 90, nota: 'B' };

/**
 * Monta, via API, uma oferta nova com um aluno inscrito e leva esse aluno até o
 * status desejado. Cada teste cria o próprio cenário, então os testes são
 * independentes entre si, podem rodar em paralelo e repetir sobre o mesmo banco.
 *
 * Papéis: o responsável da oferta é RESPONSAVEL_PADRAO e o supervisor escolhido
 * pelo aluno é SUPERVISOR_PADRAO.
 */
export class Cenario {
  constructor(baseURL, oferta, aluno) {
    this.baseURL = baseURL;
    this.oferta = oferta;
    this.aluno = aluno;
    this.responsavel = RESPONSAVEL_PADRAO;
    this.supervisor = SUPERVISOR_PADRAO;
    this.status = 'NAO_ENVIADO';
    this.apis = new Map();
  }

  static async criar(baseURL, { oferta = {}, aluno = {} } = {}) {
    const dadosDaOferta = novaOferta(oferta);
    const dadosDoAluno = novoAluno(aluno);

    const cenario = new Cenario(baseURL, dadosDaOferta, dadosDoAluno);
    const secretario = await cenario.apiComo(USUARIOS.secretario);

    const criada = await secretario.criarOferta(dadosDaOferta);
    cenario.oferta = { ...dadosDaOferta, id: criada.id };

    const ids = await secretario.adicionarAluno(criada.id, dadosDoAluno);
    cenario.aluno = { ...dadosDoAluno, ...ids };
    return cenario;
  }

  // Credenciais do aluno do cenário: o S.02 usa o e-mail como usuário e o RA como senha.
  get credenciaisDoAluno() {
    return { usuario: this.aluno.email, senha: this.aluno.ra, nome: this.aluno.nome };
  }

  async apiComo(credenciais) {
    if (!this.apis.has(credenciais.usuario)) {
      this.apis.set(credenciais.usuario, await PescdApi.autenticar(this.baseURL, credenciais));
    }
    return this.apis.get(credenciais.usuario);
  }

  async levarAte(alvo) {
    if (alvo === 'DOCUMENTACAO_ENVIADA') {
      await this.enviarDocumentacao();
      return this;
    }
    const atual = ETAPAS_DO_ESTAGIO.indexOf(this.status);
    const destino = ETAPAS_DO_ESTAGIO.indexOf(alvo);
    if (destino < 0 || destino < atual) {
      throw new Error(`Não é possível levar o aluno de ${this.status} para ${alvo}.`);
    }
    for (let i = atual + 1; i <= destino; i++) {
      await this.executar(ETAPAS_DO_ESTAGIO[i]);
    }
    return this;
  }

  async executar(etapa) {
    const aluno = await this.apiComo(this.credenciaisDoAluno);
    const supervisor = await this.apiComo(this.supervisor);
    const responsavel = await this.apiComo(this.responsavel);
    const { id: ofertaId } = this.oferta;
    const { inscricaoId, alunoId } = this.aluno;

    switch (etapa) {
      case 'PLANO_ENVIADO': {
        const professores = await aluno.contexto.get('/api/aluno/ofertas/professors');
        const lista = await professores.json();
        const escolhido = lista.find((p) => p.fullName === this.supervisor.nome);
        await aluno.enviarPlano(inscricaoId, { ...dadosDoPlano(), supervisorId: escolhido.id }, pdf('plano.pdf'));
        break;
      }
      case 'PLANO_APROVADO':
        await supervisor.aprovarPlano(ofertaId, alunoId, 'Plano aprovado pelo teste E2E');
        break;
      case 'RELATORIO_ENVIADO':
        await aluno.enviarRelatorio(inscricaoId, { frequencia: FREQUENCIA_DO_ALUNO }, pdf('relatorio.pdf'));
        break;
      case 'RELATORIO_APROVADO_SUPERVISOR':
        await supervisor.aprovarRelatorio(ofertaId, alunoId, AVALIACAO);
        break;
      case 'CONCLUIDO_RESPONSAVEL':
        await responsavel.concluirRelatorio(ofertaId, alunoId, AVALIACAO);
        break;
      default:
        throw new Error(`Etapa desconhecida: ${etapa}`);
    }
    this.status = etapa;
  }

  // Caminho alternativo ao estágio (AL.03 -> PR.02).
  async enviarDocumentacao() {
    const aluno = await this.apiComo(this.credenciaisDoAluno);
    await aluno.enviarDocumentacao(this.aluno.inscricaoId, dadosDaDocumentacao(), pdf('documentacao.pdf'));
    this.status = 'DOCUMENTACAO_ENVIADA';
  }

  // PR.03 via API: deixa a oferta "Aguardando encerramento do secretário".
  async solicitarEncerramento() {
    const responsavel = await this.apiComo(this.responsavel);
    await responsavel.encerrarOfertaComoResponsavel(this.oferta.id, 'Lições aprendidas registradas pelo teste E2E');
  }

  async encerrar() {
    await Promise.all([...this.apis.values()].map((api) => api.encerrar()));
    this.apis.clear();
  }
}
