pipeline {
    agent any

    tools {
        jdk 'JAVA_HOME'
        maven 'M2_HOME'
    }

    triggers {
        pollSCM('H/5 * * * *')
    }

    options {
        timestamps()
        timeout(time: 45, unit: 'MINUTES')
        disableConcurrentBuilds()
        buildDiscarder(logRotator(numToKeepStr: '10'))
    }

    environment {
        TAG = "${BUILD_NUMBER}"
    }

    stages {
        stage('Checkout') {
            steps {
                checkout scm
            }
        }

        stage('Backend : build et tests') {
            steps {
                dir('backend') {
                    sh 'mvn -B clean package'
                }
            }
            post {
                always {
                    junit 'backend/target/surefire-reports/*.xml'
                }
            }
        }

        stage('Frontend : build et tests') {
            steps {
                dir('frontend') {
                    sh 'npm ci'
                    sh 'npm test -- --watch=false --coverage --coverage-reporters=lcov'
                    sh 'npm run build'
                }
            }
        }

        stage('SonarQube : backend') {
            steps {
                withSonarQubeEnv('sonarqube') {
                    dir('backend') {
                        sh 'mvn -B org.sonarsource.scanner.maven:sonar-maven-plugin:sonar'
                    }
                }
            }
        }

        stage('Quality Gate') {
            steps {
                timeout(time: 5, unit: 'MINUTES') {
                    waitForQualityGate abortPipeline: true
                }
            }
        }

        stage('SonarQube : frontend') {
            steps {
                withSonarQubeEnv('sonarqube') {
                    dir('frontend') {
                        sh 'npx --yes @sonar/scan -Dsonar.host.url=$SONAR_HOST_URL -Dsonar.token=$SONAR_AUTH_TOKEN'
                    }
                }
            }
        }

        stage('Nexus : publication du JAR') {
            steps {
                withCredentials([usernamePassword(credentialsId: 'nexus-credentials',
                        usernameVariable: 'NEXUS_USER', passwordVariable: 'NEXUS_PASS')]) {
                    dir('backend') {
                        sh 'mvn -B deploy -DskipTests -s ../jenkins/maven-settings.xml'
                    }
                }
            }
        }

        stage('Docker : build et push') {
            steps {
                withCredentials([usernamePassword(credentialsId: 'dockerhub-credentials',
                        usernameVariable: 'DOCKER_USER', passwordVariable: 'DOCKER_PASS')]) {
                    sh '''
                        echo "$DOCKER_PASS" | docker login -u "$DOCKER_USER" --password-stdin
                        for app in backend frontend; do
                            image="$DOCKER_USER/gestion-projet-$app"
                            docker build -t "$image:$TAG" -t "$image:latest" "./$app"
                            docker push "$image:$TAG"
                            docker push "$image:latest"
                        done
                    '''
                }
            }
        }

        stage('Kubernetes : déploiement') {
            steps {
                withCredentials([
                    usernamePassword(credentialsId: 'dockerhub-credentials',
                        usernameVariable: 'DOCKER_USER', passwordVariable: 'DOCKER_PASS'),
                    file(credentialsId: 'kubeconfig', variable: 'KUBECONFIG')
                ]) {
                    sh '''
                        sed -i -e "s|DOCKERHUB_USER/|$DOCKER_USER/|" -e "s|IMAGE_TAG|$TAG|" k8s/04-backend.yaml k8s/05-frontend.yaml
                        kubectl apply -f k8s/
                        kubectl -n devops rollout status deployment/mysql --timeout=300s
                        kubectl -n devops rollout status deployment/backend --timeout=300s
                        kubectl -n devops rollout status deployment/frontend --timeout=180s
                        kubectl -n devops get pods,svc
                    '''
                }
            }
        }
    }

    post {
        success {
            archiveArtifacts artifacts: 'backend/target/*.jar', fingerprint: true
        }
        always {
            sh 'docker logout || true'
        }
    }
}
