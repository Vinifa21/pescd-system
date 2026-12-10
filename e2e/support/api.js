import { request } from '@playwright/test';

async function exigirSucesso(resposta, descricao) {
  if (!resposta.ok()) {
    throw new Error(`Preparação via API falhou em "${descricao}": HTTP ${resposta.status()} ${await resposta.text()}`);
  }
  return resposta;
}

/**
 * Cliente da REST API usado SOMENTE para preparar o estado dos testes (o que o
 * teste verifica continua sendo feito pela interface). Cada instância é
 * autenticada como um usuário e só pode chamar o que o perfil dele permite.
 */
export class PescdApi {
  constructor(contexto) {
    this.contexto = contexto;
  }

  static async autenticar(baseURL, { usuario, senha }) {
    const contexto = await request.newContext({ baseURL });
    const resposta = await contexto.post('/api/auth/login', {
      data: { username: usuario, password: senha },
    });
    if (!resposta.ok()) {
      await contexto.dispose();
      throw new Error(`Não foi possível autenticar "${usuario}" via API (HTTP ${resposta.status()}).`);
    }
    return new PescdApi(contexto);
  }

  async encerrar() {
    await this.contexto.dispose();
  }

  // ---------------- Secretário ----------------

  async listarProfessores() {
    const resposta = await this.contexto.get('/api/secretary/offers/professors');
    await exigirSucesso(resposta, 'listar professores');
    return resposta.json();
  }

  async criarOferta({ nome, semestre, inicio, fim, professor }) {
    const professores = await this.listarProfessores();
    const responsavel = professores.find((p) => p.fullName === professor);
    if (!responsavel) {
      throw new Error(`Professor "${professor}" não existe no banco de dados.`);
    }
    const resposta = await this.contexto.post('/api/secretary/offers', {
      data: {
        name: nome,
        semester: semestre,
        startDate: inicio,
        endDate: fim,
        responsibleProfessorId: responsavel.id,
      },
    });
    await exigirSucesso(resposta, 'criar oferta');
    return resposta.json();
  }

  // Devolve os ids que os demais passos precisam: a inscrição (usada pelo aluno)
  // e o usuário do aluno (usado pelos professores).
  async adicionarAluno(ofertaId, { nome, email, ra }) {
    const resposta = await this.contexto.post(`/api/secretary/offers/${ofertaId}/students`, {
      data: { fullName: nome, email, ra },
    });
    await exigirSucesso(resposta, 'adicionar aluno');
    const detalhes = await resposta.json();
    const inscricao = detalhes.students.find((s) => s.student.email === email);
    return { inscricaoId: inscricao.enrollmentId, alunoId: inscricao.student.id };
  }

  // ---------------- Aluno ----------------

  async enviarPlano(inscricaoId, { codigo, nome, curso, supervisorId }, arquivo) {
    const resposta = await this.contexto.post(`/api/aluno/ofertas/${inscricaoId}/plano`, {
      multipart: {
        disciplineCode: codigo,
        disciplineName: nome,
        disciplineCourse: curso,
        supervisorId: String(supervisorId),
        file: arquivo,
      },
    });
    await exigirSucesso(resposta, 'enviar plano');
  }

  async enviarDocumentacao(inscricaoId, { instituicao, disciplina, curso, cargaHoraria }, arquivo) {
    const resposta = await this.contexto.post(`/api/aluno/ofertas/${inscricaoId}/documentacao`, {
      multipart: {
        institutionName: instituicao,
        disciplineName: disciplina,
        disciplineCourse: curso,
        workloadHours: String(cargaHoraria),
        file: arquivo,
      },
    });
    await exigirSucesso(resposta, 'enviar documentação');
  }

  async enviarRelatorio(inscricaoId, { frequencia }, arquivo) {
    const resposta = await this.contexto.post(`/api/aluno/ofertas/${inscricaoId}/relatorio`, {
      multipart: { frequency: String(frequencia), file: arquivo },
    });
    await exigirSucesso(resposta, 'enviar relatório');
  }

  // ---------------- Professor supervisor ----------------

  async aprovarPlano(ofertaId, alunoId, parecer) {
    const url = `/api/professor/supervisor/offers/${ofertaId}/students/${alunoId}/work-plan/approve`;
    await exigirSucesso(await this.contexto.post(url, { data: { parecer } }), 'aprovar plano');
  }

  async aprovarRelatorio(ofertaId, alunoId, { parecer, frequencia, nota }) {
    const url = `/api/professor/supervisor/offers/${ofertaId}/students/${alunoId}/report/approve`;
    const resposta = await this.contexto.post(url, {
      data: { parecer, frequencia, notaSugestao: nota },
    });
    await exigirSucesso(resposta, 'aprovar relatório (supervisor)');
  }

  // ---------------- Professor responsável ----------------

  async concluirRelatorio(ofertaId, alunoId, { parecer, frequencia, nota }) {
    const url = `/api/professor/responsavel/offers/${ofertaId}/students/${alunoId}/report/conclude`;
    const resposta = await this.contexto.post(url, { data: { parecer, frequencia, nota } });
    await exigirSucesso(resposta, 'concluir relatório');
  }

  async analisarDocumentacao(ofertaId, alunoId, { parecer, frequencia, nota }) {
    const url = `/api/professor/responsavel/offers/${ofertaId}/students/${alunoId}/documentation/analyze`;
    const resposta = await this.contexto.post(url, { data: { parecer, frequencia, nota } });
    await exigirSucesso(resposta, 'analisar documentação');
  }

  async encerrarOfertaComoResponsavel(ofertaId, licoesAprendidas) {
    const url = `/api/professor/responsavel/offers/${ofertaId}/close`;
    const resposta = await this.contexto.post(url, { data: { lessonsLearned: licoesAprendidas } });
    await exigirSucesso(resposta, 'encerrar oferta (responsável)');
  }
}
