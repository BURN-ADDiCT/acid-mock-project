docker run --name acidfin \
  -e MYSQL_ROOT_PASSWORD=1234abcd \
  -e MYSQL_DATABASE=vehicle_project \
  -p 3306:3306 \
  -d mysql:8.0