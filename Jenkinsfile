
pipeline {
    agent {
        label 'ayush'
    }

    options {
        skipDefaultCheckout(true)
    }

    stages {
        stage('Checkout') {
            steps {
                echo 'Starting source code checkout...'

                checkout scm

                echo 'Source code checkout completed!'
            }
        }

        stage('Backend Build') {
            steps {
                echo 'Building Spring Boot backend...'

                dir('backend') {
                    sh 'mvn -B -DskipTests clean package'
                }

                echo 'Backend build completed!'
            }
        }

        stage('Backend Unit Tests') {
            steps {
                echo 'Running backend unit tests...'

                dir('backend') {
                    sh 'mvn -B test'
                }

                echo 'Backend tests completed!'
            }
        }
    }
}
