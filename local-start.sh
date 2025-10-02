#!/bin/bash
export DYNAMODB_ENDPOINT=http://localhost:8000
sam local start-api --template .aws-sam/build/template.yaml --env-vars env.json