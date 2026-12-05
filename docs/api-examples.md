# API examples

Start the backend on port 8080 before running these examples. They use demo data only.

## Login

```bash
curl --request POST http://localhost:8080/api/v1/auth/login \
  --header 'Content-Type: application/json' \
  --data '{
    "email": "student@orderflow.dev",
    "password": "student123"
  }'
```

Copy the returned `accessToken` into a shell variable:

```bash
ORDERFLOW_TOKEN='paste-token-here'
```

## Browse products

```bash
curl 'http://localhost:8080/api/v1/products?query=keyboard&size=12'
```

## Create an order

The same idempotency key and body may be submitted repeatedly; only one order is created.

```bash
curl --request POST http://localhost:8080/api/v1/orders \
  --header "Authorization: Bearer ${ORDERFLOW_TOKEN}" \
  --header 'Content-Type: application/json' \
  --header 'Idempotency-Key: readme-checkout-001' \
  --data '{
    "items": [
      {
        "productId": "10000000-0000-0000-0000-000000000001",
        "quantity": 1
      }
    ],
    "shippingCity": "Astana",
    "shippingAddress": "12 Student Avenue, apartment 8",
    "paymentToken": "tok_demo_success"
  }'
```

The first response is `201 Created`. An identical replay is `200 OK` with `Idempotent-Replayed: true`.

## Exercise failure handling

Use `tok_demo_declined` to receive `422 PAYMENT_DECLINED`.

Use a city other than Astana, Aktobe or Almaty to receive `422 DELIVERY_UNAVAILABLE`. If payment was already authorized, the mock gateway records a refund and the database transaction restores stock.

## List owned orders

```bash
curl http://localhost:8080/api/v1/orders \
  --header "Authorization: Bearer ${ORDERFLOW_TOKEN}"
```

## Cancel an order

```bash
ORDER_ID='paste-order-id-here'

curl --request POST "http://localhost:8080/api/v1/orders/${ORDER_ID}/cancel" \
  --header "Authorization: Bearer ${ORDERFLOW_TOKEN}"
```

Repeating the cancellation returns the same cancelled order without increasing stock twice.

## Admin restock

Log in with the demo admin account, replace `ORDERFLOW_TOKEN`, then run:

```bash
PRODUCT_ID='10000000-0000-0000-0000-000000000001'

curl --request POST "http://localhost:8080/api/v1/admin/products/${PRODUCT_ID}/stock" \
  --header "Authorization: Bearer ${ORDERFLOW_TOKEN}" \
  --header 'Content-Type: application/json' \
  --data '{"quantity": 5}'
```
