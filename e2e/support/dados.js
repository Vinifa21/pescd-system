import { USUARIOS } from './constantes.js';

// Sufixo curto e único por chamada: evita colisão entre testes em paralelo e
// entre execuções diferentes sobre o mesmo banco.
export function sufixoUnico() {
  return `${Date.now().toString(36)}${Math.random().toString(36).slice(2, 6)}`;
}

export function novaOferta(sobrescritas = {}) {
  const sufixo = sufixoUnico();
  return {
    nome: `Oferta E2E ${sufixo}`,
    semestre: '2099/1',
    inicio: '2099-02-01',
    fim: '2099-06-30',
    professor: USUARIOS.levada.nome,
    ...sobrescritas,
  };
}

// Aluno novo: o S.02 usa o e-mail como nome de usuário e o RA como senha.
export function novoAluno(sobrescritas = {}) {
  const sufixo = sufixoUnico();
  return {
    nome: `Aluno E2E ${sufixo}`,
    email: `aluno.${sufixo}@e2e.pescd.test`,
    ra: `RA${sufixo}`,
    ...sobrescritas,
  };
}

export function dadosDoPlano(sobrescritas = {}) {
  return {
    codigo: '1000123',
    nome: 'Algoritmo e Estrutura de Dados I',
    curso: 'Bacharelado em Ciência da Computação',
    ...sobrescritas,
  };
}

export function dadosDaDocumentacao(sobrescritas = {}) {
  return {
    instituicao: 'Universidade Federal de São Carlos',
    disciplina: 'Aprendizado de Máquina I',
    curso: 'Bacharelado em Ciência da Computação',
    cargaHoraria: '60',
    ...sobrescritas,
  };
}
