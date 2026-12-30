#!/bin/bash
set -e

aws --endpoint-url http://localhost:4566 sqs create-queue --queue-name order-requests
aws --endpoint-url http://localhost:4566 sqs create-queue --queue-name order-results