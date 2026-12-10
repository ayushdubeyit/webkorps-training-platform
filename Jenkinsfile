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


        stage('Verify CI Prerequisites') {
            steps {
                sh '''
                    set -eu

                    java_version="$(java -version 2>&1 | awk -F '"' 'NR == 1 { print $2 }')"
                    case "$java_version" in
                        21*) echo "Java 21 available." ;;
                        *) echo "ERROR: Java 21 is required; found ${java_version:-unknown}." >&2; exit 1 ;;
                    esac

                    mvn_output="$(mvn -version 2>&1)"
                    printf '%s\\n' "$mvn_output"
                    mvn_java_major="$(printf '%s\\n' "$mvn_output" | sed -n 's/^Java version: \\([0-9][0-9]*\\).*/\\1/p' | head -n 1)"
                    if [ "$mvn_java_major" != 21 ]; then
                        echo "ERROR: Maven must run with Java 21; found ${mvn_java_major:-unknown}." >&2
                        exit 1
                    fi

                    command -v openssl >/dev/null 2>&1 || { echo 'ERROR: OpenSSL is required to generate ephemeral CI secrets.' >&2; exit 1; }
                    docker --version
                    docker info --format 'Docker daemon available (server {{.ServerVersion}}).'
                '''
            }
        }

        stage('Backend Build') {
            steps {
                echo 'Compiling Spring Boot backend...'
                dir('backend') {
                    sh 'mvn -B compile'
                }
                echo 'Backend compilation completed!'
            }
        }

        stage('Backend Unit Tests') {
            steps {
                echo 'Running the complete backend test suite with disposable MySQL 8.4...'
                dir('backend') {
                    sh '''
                        set -eu
                        set +x
                        umask 077

                        container_id=''
                        cid_file="$(mktemp)"
                        rm -f "$cid_file"

                        cleanup() {
                            result=$?
                            trap - EXIT HUP INT TERM

                            if [ -z "$container_id" ] && [ -s "$cid_file" ]; then
                                container_id="$(cat "$cid_file")"
                            fi

                            if [ -n "$container_id" ]; then
                                # MySQL declares an anonymous data volume; remove only volumes attached to this exact container.
                                if docker rm --force --volumes "$container_id" >/dev/null; then
                                    echo "Removed this build's temporary MySQL container."
                                else
                                    echo "ERROR: Could not remove this build's temporary MySQL container." >&2
                                    if [ "$result" -eq 0 ]; then result=1; fi
                                fi
                            fi

                            rm -f "$cid_file" || true
                            exit "$result"
                        }

                        trap cleanup EXIT
                        trap 'exit 129' HUP
                        trap 'exit 130' INT
                        trap 'exit 143' TERM

                        MYSQL_ROOT_PASSWORD="$(openssl rand -hex 32)"
                        MYSQL_PASSWORD="$(openssl rand -hex 32)"
                        WTP_E2E_JWT_SECRET="$(openssl rand -hex 32)"
                        MYSQL_USER=wtp_ci
                        export MYSQL_ROOT_PASSWORD MYSQL_PASSWORD MYSQL_USER

                        container_name="wtp-e2e-mysql-${BUILD_NUMBER:-local}-${EXECUTOR_NUMBER:-0}-$$"
                        docker run --detach \\
                            --name "$container_name" \\
                            --cidfile "$cid_file" \\
                            --publish 127.0.0.1::3306 \\
                            --env MYSQL_ROOT_PASSWORD \\
                            --env MYSQL_DATABASE=webkorps_training_e2e \\
                            --env MYSQL_USER \\
                            --env MYSQL_PASSWORD \\
                            --health-cmd 'mysqladmin ping -h 127.0.0.1 --silent' \\
                            --health-interval 2s \\
                            --health-timeout 3s \\
                            --health-retries 60 \\
                            --health-start-period 20s \\
                            mysql:8.4 >/dev/null

                        container_id="$(cat "$cid_file")"
                        if [ -z "$container_id" ]; then
                            echo 'ERROR: Docker did not provide the temporary MySQL container ID.' >&2
                            exit 1
                        fi

                        health_status=starting
                        attempt=0
                        while [ "$attempt" -lt 90 ]; do
                            health_status="$(docker inspect --format '{{if .State.Health}}{{.State.Health.Status}}{{else}}unknown{{end}}' "$container_id" 2>/dev/null || true)"
                            if [ "$health_status" = healthy ]; then break; fi
                            if [ "$health_status" = unhealthy ] || [ "$health_status" = exited ] || [ "$health_status" = dead ]; then break; fi
                            attempt=$((attempt + 1))
                            sleep 2
                        done

                        if [ "$health_status" != healthy ]; then
                            echo "ERROR: Temporary MySQL did not become healthy (status: ${health_status:-unknown}). Diagnostics follow; no environment values are printed." >&2
                            docker inspect --format 'Container state={{.State.Status}}, health={{if .State.Health}}{{.State.Health.Status}}{{else}}unavailable{{end}}' "$container_id" >&2 || true
                            docker logs --tail 40 "$container_id" >&2 || true
                            exit 1
                        fi

                        db_port="$(docker port "$container_id" 3306/tcp | awk -F: 'NR == 1 { print $NF }')"
                        case "$db_port" in
                            ''|*[!0-9]*)
                                echo 'ERROR: Could not determine the loopback-published MySQL port.' >&2
                                docker inspect --format 'Container state={{.State.Status}}, health={{.State.Health.Status}}' "$container_id" >&2 || true
                                exit 1
                                ;;
                        esac

                        jdbc_url="jdbc:mysql://127.0.0.1:${db_port}/webkorps_training_e2e?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC"
                        export WTP_E2E_DB_URL="$jdbc_url"
                        export WTP_TEST_DB_URL="$jdbc_url"
                        export WTP_E2E_DB_USERNAME="$MYSQL_USER"
                        export WTP_TEST_DB_USERNAME="$MYSQL_USER"
                        export WTP_E2E_DB_PASSWORD="$MYSQL_PASSWORD"
                        export WTP_TEST_DB_PASSWORD="$MYSQL_PASSWORD"
                        export WTP_E2E_JWT_SECRET
                        unset MYSQL_ROOT_PASSWORD MYSQL_PASSWORD
                        export WTP_E2E_AWS_REGION=us-east-1
                        export WTP_E2E_S3_BUCKET=wtp-ci-no-s3-operations

                        # Dummy credentials prevent accidental use of an agent AWS identity.
                        export AWS_ACCESS_KEY_ID=CI_NO_AWS_ACCESS
                        export AWS_SECRET_ACCESS_KEY=CI_NO_AWS_SECRET
                        export AWS_SESSION_TOKEN=''
                        export AWS_REGION=us-east-1
                        export AWS_S3_BUCKET_NAME=wtp-ci-no-s3-operations
                        export AWS_SHARED_CREDENTIALS_FILE=/dev/null
                        export AWS_CONFIG_FILE=/dev/null
                        export AWS_EC2_METADATA_DISABLED=true
                        unset AWS_PROFILE AWS_WEB_IDENTITY_TOKEN_FILE AWS_ROLE_ARN AWS_CONTAINER_CREDENTIALS_RELATIVE_URI AWS_CONTAINER_CREDENTIALS_FULL_URI || true

                        echo "Temporary MySQL is healthy on loopback port ${db_port}; database is webkorps_training_e2e."
                        if mvn -B test; then
                            echo 'Complete backend Maven test suite passed.'
                        else
                            test_status=$?
                            echo 'Backend tests failed; temporary MySQL diagnostics follow.' >&2
                            docker inspect --format 'Container state={{.State.Status}}, health={{.State.Health.Status}}' "$container_id" >&2 || true
                            docker logs --tail 40 "$container_id" >&2 || true
                            exit "$test_status"
                        fi
                    '''
                }
            }
        }

        stage('Frontend Build') {
            steps {
                echo 'Building React frontend...'

                dir('frontend') {
                    sh 'npm ci'
                    sh 'npm run build'
                }

                echo 'Frontend build completed!'
            }
        }

        stage('Docker Image Build') {
            steps {
                echo 'Building WTP Docker images...'

                sh '''
                    set -e

                    docker build \
                        -t wtp-backend:${BUILD_NUMBER} \
                        ./backend

                    docker build \
                        -t wtp-frontend:${BUILD_NUMBER} \
                        ./frontend
                '''

                echo 'Both Docker images built successfully!'
            }
        }
        stage('ECR Login') {
            steps {
                echo 'Authenticating with Amazon ECR...'

                sh '''
                    set -eu

                    aws --version

                    aws ecr get-login-password --region us-east-1 \
                        | docker login \
                            --username AWS \
                            --password-stdin \
                            756536536458.dkr.ecr.us-east-1.amazonaws.com
                '''

                echo 'ECR authentication successful!'
            }
        }
        stage('Push Images to ECR') {
            steps {
                echo 'Tagging and pushing WTP images to ECR...'

                sh '''
                    set -eu

                    REGISTRY="756536536458.dkr.ecr.us-east-1.amazonaws.com"

                    docker tag wtp-backend:${BUILD_NUMBER} \
                        ${REGISTRY}/wtp-backend:${BUILD_NUMBER}

                    docker tag wtp-frontend:${BUILD_NUMBER} \
                        ${REGISTRY}/wtp-frontend:${BUILD_NUMBER}

                    docker push ${REGISTRY}/wtp-backend:${BUILD_NUMBER}

                    docker push ${REGISTRY}/wtp-frontend:${BUILD_NUMBER}
                '''

                echo 'Both WTP images pushed successfully to ECR!'
            }
        }
    }




    post {
        always {
            archiveArtifacts artifacts: 'backend/target/surefire-reports/**/*.xml', allowEmptyArchive: true
        }
    }
}
