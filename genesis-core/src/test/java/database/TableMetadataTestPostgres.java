
package database;

import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.labs.genesis.config.Constantes;
import org.labs.genesis.config.langage.generator.project.ProjectGenerator;
import org.labs.genesis.connexion.Credentials;
import org.labs.genesis.connexion.model.TableMetadata;

import java.sql.Connection;
import java.util.Arrays;

@Disabled("Temporaire : nécessite une base PostgreSQL locale")
public class TableMetadataTestPostgres {

    Credentials credentials;

    public TableMetadataTestPostgres() {
        this.credentials = new Credentials()
                .setHost("localhost")
                .setPort("5432")
                .setSchemaName("public")
                .setDatabaseName("postgres")
                .setUser("postgres")
                .setPwd("root");
    }


    @Test
    void listTableMetadata() {
        int databaseId = Constantes.PostgreSQL_ID;
        int languageId = Constantes.Java_ID;
        int frameworkId=Constantes.Spring_REST_API_ID;

        var database = ProjectGenerator.databases.get(databaseId);
        var language = ProjectGenerator.languages.get(languageId);
        var  framework= ProjectGenerator.frameworks.get(frameworkId);


        try (Connection connection = database.getConnection(credentials)) {
            TableMetadata[] entities = database.getEntities(connection, credentials, language,framework).toArray(new TableMetadata[0]);
            System.out.println("\n\nEntities : \n" + Arrays.toString(entities) + "\n\n");
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    @Test
    void listViewMetadata() {
        int databaseId = Constantes.PostgreSQL_ID;
        int languageId = Constantes.Java_ID;
        int frameworkId=Constantes.Spring_REST_API_ID;

        var database = ProjectGenerator.databases.get(databaseId);
        var language = ProjectGenerator.languages.get(languageId);
        var  framework= ProjectGenerator.frameworks.get(frameworkId);

        try (Connection connection = database.getConnection(credentials)) {
            TableMetadata[] entities = database.getViews(connection, credentials, language,framework).toArray(new TableMetadata[0]);
            System.out.println("\n\nEntities : \n" + Arrays.toString(entities) + "\n\n");
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

}
