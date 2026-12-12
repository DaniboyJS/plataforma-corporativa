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

## 8. Banco de dados e usuários para teste

O sistema utiliza SQLite para persistência local das informações, dispensando a necessidade de um servidor externo de banco de dados.

Os arquivos de banco de dados utilizados pela aplicação ficam no diretório `data/`, conforme a configuração do projeto.

### Contas de acesso pré-configuradas

As contas abaixo já possuem senha e perfil definidos na configuração de dados de teste. Elas podem ser utilizadas diretamente na tela de login.

| Usuário | E-mail | Perfil | Senha |
|---|---|---|---|
| Ana Souza | `ana.souza@empresa.com` | Funcionário | `AnaTeste123` |
| Carlos Oliveira | `carlos.oliveira@empresa.com` | Gestor | `CarlosTeste123` |
| Mariana Santos | `mariana.santos@empresa.com` | Diretor | `MarianaTeste123` |

### Funcionários para testar o primeiro acesso

Os funcionários abaixo também estão disponíveis na base de dados, mas não possuem senha nem perfil de acesso pré-configurados. Eles podem ser utilizados para testar o fluxo de **Primeiro Acesso**: informe o e-mail correspondente na tela de primeiro acesso e conclua o cadastro da senha conforme as instruções apresentadas pela aplicação.

| Funcionário | E-mail | Utilização |
|---|---|---|
| João Silva | `joao.silva@empresa.com` | Primeiro acesso |
| Maria Oliveira | `maria.oliveira@empresa.com` | Primeiro acesso |
| Pedro Santos | `pedro.santos@empresa.com` | Primeiro acesso |
| Lucas Pereira | `lucas.pereira@empresa.com` | Primeiro acesso |
| Julia Costa | `julia.costa@empresa.com` | Primeiro acesso |
| Gabriel Almeida | `gabriel.almeida@empresa.com` | Primeiro acesso |
| Beatriz Rodrigues | `beatriz.rodrigues@empresa.com` | Primeiro acesso |
| Rafael Ferreira | `rafael.ferreira@empresa.com` | Primeiro acesso |
| Laura Gomes | `laura.gomes@empresa.com` | Primeiro acesso |
| Matheus Ribeiro | `matheus.ribeiro@empresa.com` | Primeiro acesso |
| Isabela Martins | `isabela.martins@empresa.com` | Primeiro acesso |
| Felipe Carvalho | `felipe.carvalho@empresa.com` | Primeiro acesso |
| Camila Lopes | `camila.lopes@empresa.com` | Primeiro acesso |
| Bruno Barbosa | `bruno.barbosa@empresa.com` | Primeiro acesso |
| Amanda Lima | `amanda.lima@empresa.com` | Primeiro acesso |
| Gustavo Gomes | `gustavo.gomes@empresa.com` | Primeiro acesso |
| Leticia Araujo | `leticia.araujo@empresa.com` | Primeiro acesso |
| Thiago Fernandes | `thiago.fernandes@empresa.com` | Primeiro acesso |
| Mariana Rocha | `mariana.rocha@empresa.com` | Primeiro acesso |
| Vinicius Dias | `vinicius.dias@empresa.com` | Primeiro acesso |
| Isadora Castro | `isadora.castro@empresa.com` | Primeiro acesso |
| Eduardo Nunes | `eduardo.nunes@empresa.com` | Primeiro acesso |
| Larissa Moreira | `larissa.moreira@empresa.com` | Primeiro acesso |
| Daniel Cardoso | `daniel.cardoso@empresa.com` | Primeiro acesso |
| Nicole Teixeira | `nicole.teixeira@empresa.com` | Primeiro acesso |
| André Correia | `andre.correia@empresa.com` | Primeiro acesso |
| Sofia Mendes | `sofia.mendes@empresa.com` | Primeiro acesso |

**Observação:** as credenciais são destinadas exclusivamente à utilização e demonstração do projeto. Os funcionários listados para primeiro acesso não possuem uma senha padrão: a senha deve ser cadastrada durante o próprio fluxo de primeiro acesso.

## 9. Ferramentas de apoio

Durante o desenvolvimento do projeto, foi utilizada a ferramenta ChatGPT (OpenAI) como recurso de apoio, principalmente para:

- Auxílio na implementação e revisão de código.
- Identificação e correção de erros.
- Discussão sobre arquitetura e organização do sistema.
- Apoio na elaboração da documentação técnica.

As decisões de desenvolvimento, integração dos componentes e validação da aplicação foram conduzidas pelo autor do projeto.
