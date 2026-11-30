# Site Núcleo Viva — www.nviva.com.br

Site com **backend em Java** (Spring Boot + banco SQLite) e **frontend em HTML, CSS e JavaScript**.
O navegador só entende HTML, CSS e JavaScript, por isso a parte visual usa essas três linguagens;
toda a parte do servidor (login, banco de dados, fotos, usuários) está em Java.

## Onde está cada parte do código

| O que você quer mudar | Arquivo |
| --- | --- |
| Textos, seções e menus da página | `src/main/resources/static/index.html` |
| Cores, degradê, tamanhos, aba lateral | `src/main/resources/static/styles.css` |
| Comportamento da página (aba lateral, painel) | `src/main/resources/static/app.js` |
| Logo | `src/main/resources/static/logo.jpg` |
| Início do servidor Java | `src/main/java/br/com/nviva/NucleoVivaApplication.java` |
| Criação do banco e textos padrão | `src/main/java/br/com/nviva/config/BancoDeDados.java` |
| Login, sair e troca de senha | `src/main/java/br/com/nviva/controller/LoginController.java` |
| Textos do site (Dados do site) | `src/main/java/br/com/nviva/controller/SiteController.java` |
| Programação dos 6 programas | `src/main/java/br/com/nviva/controller/ProgramacaoController.java` |
| Endereços (Onde Estamos) | `src/main/java/br/com/nviva/controller/LocalController.java` |
| Fotos e galeria | `src/main/java/br/com/nviva/controller/FotoController.java` |
| Acessos da área administrativa | `src/main/java/br/com/nviva/controller/UsuarioController.java` |
| Porta, banco, limite de fotos | `src/main/resources/application.properties` |
| Usuário e senha do administrador | `config/application.properties` (não publicar) |

Os 6 programas da aba lateral: Copa Revelando Talentos, Copa da Amizade, Festival da Alegria,
Brincando no Parque, De Férias no Clube e Rua da Gente.

## Como abrir e rodar no VS Code (Windows)

1. **Extraia o ZIP** (botão direito > *Extrair tudo*). O VS Code não abre arquivos .zip diretamente.
2. Abra o VS Code > *Arquivo > Abrir Pasta* > escolha a pasta extraída `Nucleo-Viva-final-30-11-2026`.
3. Aceite instalar as extensões recomendadas (**Extension Pack for Java**). Se não aparecer o aviso,
   procure "Extension Pack for Java" na aba de extensões.
4. Copie `config/application.properties.example` para `config/application.properties` e defina uma senha forte para o administrador inicial.
5. Dê dois cliques em `iniciar.cmd`. Na primeira execução, ele baixa o JDK 25 e o Maven para a pasta local `.mvn` se ainda não estiverem disponíveis.
6. O site abre em http://localhost:3000 no navegador. Para encerrar, pressione **Ctrl+C** na janela do inicializador.

Na primeira execução, é preciso ter conexão com a internet para baixar o JDK, o Maven e as bibliotecas do projeto.

## Área Administrativa

Use o usuário e a senha definidos em `config/application.properties` no primeiro acesso.
No painel: dados do site, programação, endereços, fotos, usuários e senha.

## Dados

- Banco: `data/nviva.sqlite` (criado sozinho).
- Fotos enviadas: `uploads/`.
- Faça backup dessas duas pastas.

## Hospedar e administrar no Render

O site precisa de um **Web Service Docker** porque o login, o painel e as APIs rodam no backend Java.
O `render.yaml` configura o serviço `nucleo-viva` com plano Starter e um disco persistente de 1 GB
montado em `/var/data`. O banco SQLite e as fotos ficam nesse disco para sobreviver a reinícios e deploys.

Para aplicar a configuração ao serviço existente:

1. No Render Dashboard, abra o serviço `nucleo-viva`. Se ele for gerenciado por Blueprint, sincronize-o com o `render.yaml` deste repositório; caso contrário, aplique as mesmas opções manualmente.
2. Selecione o plano Starter e adicione o disco `nucleo-viva-data`, montado em `/var/data` com 1 GB.
3. Configure `DATA_DIR=/var/data/db` e `UPLOAD_DIR=/var/data/uploads` nas variáveis de ambiente.
4. Configure `APP_ADMIN_USER=admin` e `APP_ADMIN_PASSWORD` no Render antes da primeira inicialização do banco. Use uma senha forte e não a publique no GitHub. Essa variável só cria o administrador quando ainda não existe usuário; alterá-la depois não redefine a senha de uma conta já criada.
5. Salve e aguarde o deploy. Depois, abra a URL do serviço e entre em **Área Administrativa**. Use a aba **Senha** para trocar a senha depois do primeiro acesso.

As alterações feitas no painel atualizam o banco e as fotos no disco do Render; elas **não criam commits no GitHub**.
Alterações no código são publicadas no GitHub e, se o serviço estiver conectado ao repositório, podem disparar um novo deploy.

### Recuperar uma senha administrativa esquecida

Depois que o disco persistente estiver ativo, adicione temporariamente `APP_ADMIN_RESET_PASSWORD` nas variáveis do Render com uma senha nova de pelo menos 12 caracteres. Salvar a variável reinicia o serviço; entre com o usuário configurado em `APP_ADMIN_USER` e essa nova senha. Em seguida, remova `APP_ADMIN_RESET_PASSWORD` do Render. O sistema guarda apenas um hash para não reaplicar o reset em reinícios posteriores.

Antes de divulgar fotos de crianças, confira as autorizações dos responsáveis.
