#Master Pipeline
1: open SSH tunnel
2: Run cloud update profiles

#Major KARAF commands:
feature:repo-add mvn:com.condast/com.condast.karaf.master/1.0.0-SNAPSHOT/xml/features
feature:repo-refresh
feature:install -v com.condast.master.features/1.0.0

#Important test commands
