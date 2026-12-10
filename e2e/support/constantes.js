// Contas criadas pelo DataInitializer (RNG-3). São usadas somente para
// autenticar: os testes que alteram dados criam as próprias ofertas e alunos
// (ver support/cenario.js), então não dependem do estado deixado por outros testes.
export const USUARIOS = {
  admin: { usuario: 'admin', senha: 'admin123', nome: 'Administrador do Sistema', perfil: 'ADMIN' },
  secretario: { usuario: 'secretario', senha: '123456', nome: 'Secretário do Programa', perfil: 'SECRETARIO' },
  levada: { usuario: 'alevada', senha: '123456', nome: 'Alexandre Levada', perfil: 'PROFESSOR' },
  naldi: { usuario: 'mnaldi', senha: '123456', nome: 'Murilo Naldi', perfil: 'PROFESSOR' },
  aluno: { usuario: 'lferreira', senha: '123456', nome: 'Lucas Ferreira', perfil: 'ALUNO' },
};

// Papéis usados nos cenários: o responsável é definido na criação da oferta (S.01)
// e o supervisor é escolhido pelo aluno ao enviar o plano (AL.02).
export const RESPONSAVEL_PADRAO = USUARIOS.levada;
export const SUPERVISOR_PADRAO = USUARIOS.naldi;

// Mensagens exibidas pelo sistema (back-end e front-end).
export const MENSAGENS = {
  LOGIN_INVALIDO: 'Nome de usuário ou senha inválidos.',
  USUARIO_CRIADO: 'Usuário criado.',
  USUARIO_ATUALIZADO: 'Usuário atualizado.',
  USUARIO_REMOVIDO: 'Usuário removido.',
  REMOVER_PROPRIO_USUARIO: 'Você não pode remover seu próprio usuário.',
  EMAIL_DUPLICADO: 'Já existe um usuário com este e-mail.',
  DATA_FIM_INVALIDA: 'A data de fim deve ser depois da data de início.',
  ALUNO_ADICIONADO: 'Aluno adicionado à oferta.',
  ALUNO_JA_INSCRITO: 'Este aluno já está inscrito nesta oferta.',
  OFERTA_SEM_ALUNOS: 'Nenhum aluno inscrito ainda.',
  OFERTA_ENCERRADA: 'Oferta encerrada com sucesso.',
  OFERTA_NAO_AGUARDA_SECRETARIO: 'A oferta ainda não está aguardando encerramento do secretário.',
  OFERTA_CONCLUIDA_SOMENTE_LEITURA: 'A oferta está concluída e não pode mais ser alterada.',
  ARQUIVO_NAO_PDF: 'O arquivo deve estar no formato PDF.',
  PLANO_APROVADO: 'Plano de trabalho aprovado.',
  RELATORIO_APROVADO: 'Relatório aprovado.',
  RELATORIO_CONCLUIDO: 'Relatório concluído.',
  DOCUMENTACAO_ANALISADA: 'Documentação analisada e aprovada.',
  ALUNOS_NAO_CONCLUIDOS: 'Todos os alunos devem estar concluídos antes do encerramento.',
};

// Rótulos de status exibidos ao usuário (StudentOfferStatus / OfferStatus).
export const STATUS = {
  NAO_ENVIADO: 'Não enviado',
  PLANO_ENVIADO: 'Plano enviado',
  PLANO_APROVADO: 'Plano aprovado',
  DOCUMENTACAO_ENVIADA: 'Documentação enviada',
  RELATORIO_ENVIADO: 'Relatório enviado',
  RELATORIO_APROVADO_SUPERVISOR: 'Relatório aprovado pelo supervisor',
  CONCLUIDO_RESPONSAVEL: 'Concluído pelo responsável',
  OFERTA_EM_ANDAMENTO: 'Em andamento',
  OFERTA_AGUARDANDO_SECRETARIO: 'Aguardando encerramento do secretário',
  OFERTA_CONCLUIDA: 'Concluída',
};
