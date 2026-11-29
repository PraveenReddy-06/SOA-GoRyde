output "public_ip"     { value = aws_instance.goryde.public_ip }
output "frontend_url"  { value = "http://${aws_instance.goryde.public_ip}" }
output "gateway_url"   { value = "http://${aws_instance.goryde.public_ip}:8080" }
output "eureka_url"    { value = "http://${aws_instance.goryde.public_ip}:8761" }
