# Build the jar file
Execute the `build-and-move-jar-file.sh` script with elevated privileges.
Resulting jar file is a self-contained, fat jar.

# Prepare for successful run
If Docker installed, run the `data/mysql-8.0-docker.sh` script.
If Docker not installed, we will need to run the MySQL DB with the same details as in the docker script, if different details are used, then the correct details should be used in the application.properties file.

# Running and accessing app
- Run the jar file as a normal java app from the `/srv` directory.
- When running, access the UI homepage on `localhost:8080` from the browser, you should be redirected to the authentication page automatically.
- Once authenticated, you can also make use of the Swagger UI to easily test the API. Access the Swagger defintion on `localhost:8080/swagger-ui/index.html`
