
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
    }
}