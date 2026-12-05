# Plataforma Corporativa de Gestão de Funcionários e Trabalhos

**Universidade Federal de Itajubá (UNIFEI)**  
**Disciplina:** ECOT11A – Laboratório de Engenharia de Software I  
**Professor:** Edvard  
**Autor:** Danilo José dos Santos

## 1. Sobre o projeto

A Plataforma Corporativa de Gestão de Funcionários e Trabalhos é um sistema desktop desenvolvido com o objetivo de auxiliar na organização e no gerenciamento de atividades empresariais.

A aplicação permite centralizar informações de funcionários, equipes, trabalhos e atividades, oferecendo funcionalidades específicas de acordo com o perfil de acesso de cada usuário.

O sistema possui três perfis principais:

- **Funcionário:** acompanha seus trabalhos e atividades atribuídas.
- **Gestor:** gerencia funcionários, equipes e trabalhos.
- **Diretor:** acompanha informações gerais da organização por meio de dashboards e relatórios.

## 2. Funcionalidades

- Autenticação e controle de acesso por perfil.
- Cadastro e gerenciamento de funcionários.
- Criação e gerenciamento de equipes.
- Gerenciamento de trabalhos.
- Cadastro e atribuição de atividades.
- Atualização do andamento das atividades.
- Acompanhamento do progresso dos trabalhos.
- Dashboards e relatórios gerenciais.

## 3. Tecnologias utilizadas

- **Linguagem:** Java.
- **Interface gráfica:** JavaFX.
- **Interface declarativa:** FXML.
- **Estilização:** CSS.
- **Banco de dados:** SQLite.
- **Gerenciamento de dependências e compilação:** Maven.
- **IDE de desenvolvimento:** Eclipse.

## 4. Arquitetura

O projeto utiliza uma arquitetura organizada em camadas, separando responsabilidades entre:

- **Model:** representação das entidades e regras associadas aos dados.
- **Repository:** acesso e persistência dos dados.
- **Service:** implementação das regras de negócio.
- **Controller:** controle da interface gráfica e interação com o usuário.
- **View:** telas desenvolvidas com JavaFX e FXML.

Essa organização busca facilitar a manutenção, a reutilização de componentes e a evolução do sistema.

## 5. Como executar

*As instruções definitivas de execução serão adicionadas após a validação da configuração do projeto.*

### Pré-requisitos

- JDK compatível com a versão Java utilizada pelo projeto.
- Apache Maven.
- Git.

### Obter o projeto

```bash
git clone https://github.com/DaniboyJS/plataforma-corporativa.git
cd plataforma-corporativa
```

### Compilar e executar

*Inserir os comandos definitivos após conferir o pom.xml.*

## 6. Banco de dados

O sistema utiliza SQLite para persistência local das informações.

Os dados são armazenados em arquivos de banco de dados locais, permitindo a utilização da aplicação sem a necessidade de configurar um servidor externo de banco de dados.

## 7. Objetivo acadêmico

Este projeto foi desenvolvido como parte das atividades da disciplina ECOT11A – Laboratório de Engenharia de Software I, da Universidade Federal de Itajubá (UNIFEI).

O desenvolvimento contempla a aplicação de conceitos de engenharia de software, levantamento de requisitos, modelagem, arquitetura, implementação e testes.

## 8. Autor

**Danilo José dos Santos**  
Universidade Federal de Itajubá – UNIFEI
