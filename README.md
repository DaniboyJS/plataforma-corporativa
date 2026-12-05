# Plataforma Corporativa de Gestão de Funcionários e Trabalhos

**Universidade Federal de Itajubá (UNIFEI)**  
**Disciplina:** ECOT11A – Laboratório de Engenharia de Software I  
**Professor:** Edvard  
**Autor:** Danilo José dos Santos

## 1. Sobre o projeto

A Plataforma Corporativa de Gestão de Funcionários e Trabalhos é um sistema desktop desenvolvido com o objetivo de auxiliar na organização e no gerenciamento de atividades empresariais.

A aplicação centraliza informações de funcionários, equipes, trabalhos e atividades, oferecendo funcionalidades específicas de acordo com o perfil de acesso de cada usuário.

O sistema possui três perfis principais:

- **Funcionário:** acompanha seus trabalhos e atividades atribuídas.
- **Gestor:** gerencia funcionários, equipes e trabalhos.
- **Diretor:** possui acesso às informações gerais da organização e funcionalidades de acompanhamento gerencial.

## 2. Funcionalidades

- Autenticação e controle de acesso por perfil.
- Cadastro e gerenciamento de funcionários.
- Criação e gerenciamento de equipes.
- Gerenciamento de trabalhos.
- Cadastro e atribuição de atividades.
- Atualização do andamento das atividades.
- Acompanhamento do progresso dos trabalhos.
- Funcionalidades gerenciais e indicadores organizacionais.

## 3. Tecnologias utilizadas

| Tecnologia | Utilização |
|---|---|
| Java 25 | Linguagem de programação |
| JavaFX 25 | Interface gráfica |
| FXML | Estruturação das interfaces |
| CSS | Estilização das interfaces |
| SQLite | Banco de dados |
| SQLite JDBC 3.51.1.0 | Conexão com o banco de dados |
| Maven | Gerenciamento de dependências e compilação |
| JUnit Jupiter 6.0.1 | Testes automatizados |

## 4. Arquitetura do sistema

O projeto utiliza uma arquitetura organizada em camadas, separando responsabilidades entre:

- **Model:** representação das entidades do sistema.
- **Repository:** acesso e persistência dos dados.
- **Service:** implementação das regras de negócio.
- **Controller:** controle da interface gráfica e interação com o usuário.
- **View:** telas desenvolvidas com JavaFX e FXML.

Essa organização facilita a manutenção, a reutilização de componentes e a evolução do sistema.

## 5. Pré-requisitos

Para executar o projeto localmente, é necessário possuir:

- JDK 25 instalado.
- Apache Maven instalado.
- Git instalado.

## 6. Como obter o projeto

Clone o repositório:

```bash
git clone https://github.com/DaniboyJS/plataforma-corporativa.git
```

Entre na pasta do projeto:

```bash
cd plataforma-corporativa
```

## 7. Como compilar e executar

Com o JDK e o Maven configurados, execute os comandos na raiz do projeto.

### Compilação

```bash
mvn clean package
```

### Execução

```bash
mvn javafx:run
```

### Execução dos testes automatizados

```bash
mvn test
```

O Maven realiza o gerenciamento das dependências e utiliza o plugin do JavaFX configurado no projeto para iniciar a aplicação.

## 8. Banco de dados

O sistema utiliza SQLite para persistência local das informações, dispensando a necessidade de um servidor externo de banco de dados.

Os arquivos de banco de dados utilizados pela aplicação ficam no diretório `data/`, conforme a configuração do projeto.

## 9. Ferramentas de apoio

Durante o desenvolvimento do projeto, foi utilizada a ferramenta ChatGPT (OpenAI) como recurso de apoio, principalmente para:

- Auxílio na implementação e revisão de código.
- Identificação e correção de erros.
- Discussão sobre arquitetura e organização do sistema.
- Apoio na elaboração da documentação técnica.

As decisões de desenvolvimento, integração dos componentes e validação da aplicação foram conduzidas pelo autor do projeto.
